package com.yantuji;

import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.config.WebConfig;
import com.yantuji.module.diary.dto.DiaryDtos;
import com.yantuji.module.diary.mapper.StudyDiaryMapper;
import com.yantuji.module.diary.service.DiaryService;
import com.yantuji.module.pomodoro.mapper.PomodoroSessionMapper;
import com.yantuji.module.stage.dto.StageDtos;
import com.yantuji.module.stage.mapper.PlanStageMapper;
import com.yantuji.module.stage.service.StageService;
import com.yantuji.module.todo.dto.TodoDtos;
import com.yantuji.module.todo.entity.TodoTaskEntity;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import com.yantuji.module.todo.service.TodoService;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.UserMapper;
import com.yantuji.security.AuthInterceptor;
import com.yantuji.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 离线扩展覆盖：补全阶段、日记、待办、CORS 与 JWT 路径，不启 Spring、不引 Mockito。 */
class ServiceCoverageTest {

    private static final String USER = "u-coverage";

    static class Repo implements InvocationHandler {
        final Map<Long, Object> rows = new LinkedHashMap<>();
        long seq = 1;
        boolean suppressList = false;

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method.getName();
            if ("insert".equals(name) && args != null && args.length == 1) {
                setId(args[0], seq);
                rows.put(seq, args[0]);
                return 1;
            }
            if ("selectById".equals(name) && args != null && args.length == 1) {
                if (args[0] instanceof Number n) return rows.get(n.longValue());
                for (Object row : rows.values()) {
                    if (args[0].equals(id(row))) return row;
                }
                return null;
            }
            if ("selectList".equals(name)) {
                if (suppressList) return List.of();
                List<Object> active = new ArrayList<>();
                for (Object row : rows.values()) {
                    if (!Integer.valueOf(1).equals(deleted(row))) active.add(row);
                }
                return active;
            }
            if ("selectCount".equals(name)) return (long) rows.size();
            if ("selectOne".equals(name)) return rows.isEmpty() ? null : rows.values().iterator().next();
            if ("updateById".equals(name) && args != null && args.length == 1) {
                Object candidate = args[0];
                for (Map.Entry<Long, Object> e : rows.entrySet()) {
                    if (id(e.getValue()) != null && id(e.getValue()).equals(id(candidate))) {
                        e.setValue(candidate);
                        break;
                    }
                }
                return 1;
            }
            if ("deleteById".equals(name)) return 1;
            Class<?> t = method.getReturnType();
            if (t == int.class) return 0;
            if (t == long.class) return 0L;
            if (t == boolean.class) return false;
            return null;
        }

        private static Object id(Object entity) {
            try {
                Object v = entity.getClass().getMethod("getId").invoke(entity);
                return v instanceof Number n ? n.longValue() : v;
            } catch (Exception e) { return null; }
        }

        private static Integer deleted(Object entity) {
            try {
                Object v = entity.getClass().getMethod("getDeleted").invoke(entity);
                return v instanceof Number n ? n.intValue() : null;
            } catch (Exception e) { return null; }
        }

        private static void setId(Object entity, long id) {
            try {
                entity.getClass().getMethod("setId", Long.class).invoke(entity, id);
            } catch (Exception ignored) {
                try {
                    entity.getClass().getMethod("setId", String.class).invoke(entity, "u-" + id);
                } catch (Exception alsoIgnored) { }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Repo repo) {
        return (T) Proxy.newProxyInstance(ServiceCoverageTest.class.getClassLoader(),
                new Class<?>[]{type}, repo);
    }

    private static BusinessClock clock() {
        return new BusinessClock(4, proxy(UserMapper.class, new Repo()));
    }

    private static TodoService todoService(Repo todoRepo, BusinessClock clock) {
        return new TodoService(proxy(TodoTaskMapper.class, todoRepo), clock);
    }

    private static StageService stageService(Repo stageRepo, Repo todoRepo, BusinessClock clock) {
        return new StageService(
                proxy(PlanStageMapper.class, stageRepo),
                proxy(TodoTaskMapper.class, todoRepo),
                proxy(PomodoroSessionMapper.class, new Repo()),
                proxy(StudyDiaryMapper.class, new Repo()),
                todoService(todoRepo, clock),
                clock);
    }

    private static DiaryService diaryService(Repo diaryRepo, Repo todoRepo, BusinessClock clock) {
        return new DiaryService(proxy(StudyDiaryMapper.class, diaryRepo), clock,
                null, todoService(todoRepo, clock));
    }

    @Test
    void stageCreateValidatesInputAndInitializesStatusByBusinessDay() {
        BusinessClock clock = clock();
        Repo stageRepo = new Repo();
        stageRepo.suppressList = true;
        StageService service = stageService(stageRepo, new Repo(), clock);
        LocalDate today = clock.today(USER);
        StageDtos.StageVO vo = service.create(USER, new StageDtos.CreateRequest(
                "  数学基础  ", "basic", today.minusDays(1), today.plusDays(10), 600, "刷完基础题"));
        assertEquals("数学基础", vo.name());
        assertEquals("BASIC", vo.type());
        assertEquals("IN_PROGRESS", vo.status());

        assertThrows(BizException.class, () -> service.create(USER, new StageDtos.CreateRequest(
                "  ", null, today, today.plusDays(1), 60, null)));
        assertThrows(BizException.class, () -> service.create(USER, new StageDtos.CreateRequest(
                "bad-dates", null, today.plusDays(2), today, 60, null)));
        assertThrows(BizException.class, () -> service.create(USER, new StageDtos.CreateRequest(
                "bad-minutes", null, today, today.plusDays(1), 0, null)));
    }

    @Test
    void stageLifecycleSummaryAndBatchTodos() {
        BusinessClock clock = clock();
        Repo stageRepo = new Repo();
        stageRepo.suppressList = true;
        Repo todoRepo = new Repo();
        StageService service = stageService(stageRepo, todoRepo, clock);
        LocalDate today = clock.today(USER);
        StageDtos.StageVO created = service.create(USER, new StageDtos.CreateRequest(
                "冲刺", "SPRINT", today, today.plusDays(6), 600, null));
        stageRepo.suppressList = false;

        assertEquals(created.name(), service.get(USER, created.id()).name());
        assertEquals(1, service.list(USER).size());
        assertEquals("DONE", service.setStatus(USER, created.id(), "done").status());
        assertNotNull(service.summary(USER, created.id()));
        assertThrows(BizException.class, () -> service.setStatus(USER, created.id(), "UNKNOWN"));

        List<TodoDtos.TodoVO> todos = service.batchTodos(USER, created.id(),
                new StageDtos.BatchTodoRequest("数学", 2, 30, "high"));
        assertEquals(2, todos.size());
        assertEquals("HIGH", todos.get(0).priority());
        assertThrows(BizException.class, () -> service.batchTodos(USER, created.id(),
                new StageDtos.BatchTodoRequest(null, 0, 30, null)));
        assertThrows(BizException.class, () -> service.batchTodos(USER, created.id(),
                new StageDtos.BatchTodoRequest(null, 1, 99999, null)));

        service.delete(USER, created.id());
        assertTrue(service.list(USER).isEmpty());
    }

    @Test
    void diaryCrudAndBusinessDayDefault() {
        BusinessClock clock = clock();
        Repo diaryRepo = new Repo();
        DiaryService service = diaryService(diaryRepo, new Repo(), clock);
        DiaryDtos.DiaryVO vo = service.create(USER, new DiaryDtos.CreateRequest(
                null, "  数学  ", "  今天完成了两套题  "));
        assertEquals(clock.today(USER), vo.studyDate());
        assertEquals("数学", vo.subject());
        assertEquals("今天完成了两套题", vo.content());

        assertThrows(BizException.class, () -> service.create(USER, new DiaryDtos.CreateRequest(
                null, null, "  ")));
        assertThrows(BizException.class, () -> service.create(USER, new DiaryDtos.CreateRequest(
                null, null, "x".repeat(201))));

        assertEquals("更新后", service.update(USER, vo.id(), new DiaryDtos.UpdateRequest(
                null, null, "更新后", null)).content());
        assertTrue(service.archive(USER, vo.id(), true).archived());
        assertFalse(service.archive(USER, vo.id(), false).archived());
        assertEquals(1, service.list(USER, null, null, null, "更新", true).size());
        service.delete(USER, vo.id());
        assertTrue(service.list(USER, null, null, null, null, null).isEmpty());
    }

    @Test
    void todoServiceCoversLifecycleAndBatchOperations() {
        BusinessClock clock = clock();
        Repo repo = new Repo();
        TodoService service = todoService(repo, clock);
        TodoDtos.TodoVO todo = service.create(USER, new TodoDtos.CreateRequest(
                "  做真题  ", null, null, null, "high", 45, null, null, "STAGE"));
        assertEquals("做真题", todo.title());
        assertEquals("HIGH", todo.priority());
        assertEquals("未分类", todo.subject());
        assertEquals(clock.today(USER), todo.studyDate());

        assertThrows(BizException.class, () -> service.create(USER, new TodoDtos.CreateRequest(
                " ", null, null, null, null, null, null, null, null)));
        assertEquals("DONE", service.setStatus(USER, todo.id(), "done").status());
        assertEquals(1, service.batchStatus(USER, List.of(todo.id()), "TODO"));
        assertThrows(BizException.class, () -> service.batchStatus(USER, List.of(), "TODO"));
        assertEquals("新标题", service.update(USER, todo.id(), new TodoDtos.UpdateRequest(
                "新标题", "数学", null, null, "LOW", 30, "备注", null)).title());

        TodoTaskEntity stored = (TodoTaskEntity) repo.rows.get(todo.id());
        assertEquals("备注", stored.getNote());
        service.batchDelete(USER, List.of(todo.id()));
        assertEquals(1, stored.getDeleted());
    }

    @Test
    void corsAndJwtPathsAreCovered() {
        ExposedCorsRegistry registry = new ExposedCorsRegistry();
        new WebConfig(null).addCorsMappings(registry);
        List<String> methods = registry.configs().get("/**").getAllowedMethods();
        assertTrue(methods.contains("PATCH"));
        assertTrue(methods.contains("OPTIONS"));

        JwtUtil jwt = new JwtUtil("coverage-test-secret-key-coverage-test-secret-key", 24);
        String token = jwt.issue(USER, "USER", 3);
        assertEquals(USER, jwt.parse(token).getSubject());
        assertEquals("USER", jwt.parse(token).get("role"));
        assertEquals(3, ((Number) jwt.parse(token).get("ver")).intValue());
        assertThrows(RuntimeException.class, () -> jwt.parse("not-a-jwt"));
    }

    @Test
    void interceptorRegistrationAndProfileEntityRoundTrip() {
        JwtUtil jwt = new JwtUtil("coverage-test-secret-key-coverage-test-secret-key", 24);
        WebConfig config = new WebConfig(new AuthInterceptor(jwt, proxy(UserMapper.class, new Repo())));
        config.addCorsMappings(new ExposedCorsRegistry());
        config.addInterceptors(new InterceptorRegistry());

        UserEntity user = new UserEntity();
        user.setId(USER);
        user.setCutoverHour(5);
        user.setPomodoroMinutes(50);
        user.setShortBreakMinutes(10);
        user.setLongBreakMinutes(20);
        user.setLongBreakCycle(4);
        user.setThemeMode("dark");
        user.setThemeColor("#4F46E5");
        user.setOnboardingDone(1);
        user.setTokenVersion(2);
        assertEquals(USER, user.getId());
        assertEquals(5, user.getCutoverHour());
        assertEquals(50, user.getPomodoroMinutes());
        assertEquals("dark", user.getThemeMode());
        assertEquals("#4F46E5", user.getThemeColor());
        assertEquals(1, user.getOnboardingDone());
        assertEquals(2, user.getTokenVersion());
    }

    private static class ExposedCorsRegistry extends CorsRegistry {
        Map<String, org.springframework.web.cors.CorsConfiguration> configs() {
            return getCorsConfigurations();
        }
    }
}
