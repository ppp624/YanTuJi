package com.yantuji;

import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.module.pomodoro.dto.PomodoroDtos;
import com.yantuji.module.pomodoro.entity.PomodoroSessionEntity;
import com.yantuji.module.pomodoro.mapper.PomodoroSessionMapper;
import com.yantuji.module.pomodoro.service.PomodoroService;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import com.yantuji.module.todo.service.TodoService;
import com.yantuji.module.user.dto.UserDtos;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.SubjectMapper;
import com.yantuji.module.user.mapper.UserMapper;
import com.yantuji.module.user.service.UserService;
import com.yantuji.security.JwtUtil;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 用户资料与番茄专注的离线覆盖：JDK 代理伪 Mapper，不启 Spring、不引 Mockito。 */
class UserPomodoroCoverageTest {

    private static final JwtUtil JWT = new JwtUtil("coverage-test-secret-key-coverage-test-secret-key", 24);

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, ServiceCoverageTest.Repo repo) {
        return (T) Proxy.newProxyInstance(UserPomodoroCoverageTest.class.getClassLoader(),
                new Class<?>[]{type}, repo);
    }

    private static UserService userService(ServiceCoverageTest.Repo users, ServiceCoverageTest.Repo subjects) {
        return new UserService(proxy(UserMapper.class, users), proxy(SubjectMapper.class, subjects), JWT);
    }

    private static String register(UserService service) {
        UserDtos.LoginResponse response = service.register(
                new UserDtos.RegisterRequest("tester", "Password123", "  小测  "));
        assertNotNull(response.token());
        return response.userId();
    }

    @Test
    void registerLoginAndProfileRoundTrip() {
        UserService service = userService(new ServiceCoverageTest.Repo(), new ServiceCoverageTest.Repo());
        String uid = register(service);
        assertNotNull(uid);

        UserDtos.UserVO vo = service.profile(uid);
        assertEquals("tester", vo.username());
        assertEquals("小测", vo.nickname());
        assertEquals(4, vo.cutoverHour());
        assertEquals("light", vo.themeMode());
        assertFalse(vo.onboardingDone());
        assertEquals(4, vo.subjects().size());

        assertEquals(uid, service.login(new UserDtos.LoginRequest("tester", "Password123")).userId());
        assertThrows(BizException.class, () -> service.login(new UserDtos.LoginRequest("tester", "Wrong1234")));
        assertThrows(BizException.class, () -> service.register(
                new UserDtos.RegisterRequest("ab", "Password123", "x")));
        assertThrows(BizException.class, () -> service.register(
                new UserDtos.RegisterRequest("abcd", "onlyletters", "x")));
        assertThrows(BizException.class, () -> service.register(
                new UserDtos.RegisterRequest("tester", "Password123", "dup")));
    }

    @Test
    void profileUpdateAndSubjectManagement() {
        ServiceCoverageTest.Repo users = new ServiceCoverageTest.Repo();
        UserService service = userService(users, new SubjectRepo());
        String uid = register(service);

        UserDtos.UserVO vo = service.updateProfile(uid, new UserDtos.ProfileRequest(
                "新昵称", "清华", "计算机", List.of("数学", "英语", "数学", " "),
                LocalDate.of(2027, 1, 1), 300, 5, 50, 10, 20, 5, "DARK", "#abcdef", true));
        assertEquals("新昵称", vo.nickname());
        assertEquals(List.of("数学", "英语"), vo.subjects());
        assertEquals(5, vo.cutoverHour());
        assertEquals(50, vo.pomodoroMinutes());
        assertEquals("dark", vo.themeMode());
        assertEquals("#ABCDEF", vo.themeColor());
        assertTrue(vo.onboardingDone());

        assertThrows(BizException.class, () -> service.updateProfile(uid, new UserDtos.ProfileRequest(
                null, null, null, List.of(), null, null, null, null, null, null, null, null, null, null)));
        assertThrows(BizException.class, () -> service.updateProfile(uid, new UserDtos.ProfileRequest(
                null, null, null, null, null, null, 24, null, null, null, null, null, null, null)));
        assertThrows(BizException.class, () -> service.updateProfile(uid, new UserDtos.ProfileRequest(
                null, null, null, null, null, null, null, null, null, null, null, "blue", null, null)));
        assertThrows(BizException.class, () -> service.updateProfile(uid, new UserDtos.ProfileRequest(
                null, null, null, null, null, null, null, null, null, null, null, null, "red", null)));

        assertTrue(service.subjects(uid).size() >= 4);
        UserDtos.SubjectVO added = service.addSubject(uid, new UserDtos.SubjectRequest("教育学"));
        assertEquals("教育学", added.name());
        assertThrows(BizException.class, () -> service.addSubject(uid, new UserDtos.SubjectRequest("数学")));
        assertThrows(BizException.class, () -> service.addSubject(uid, new UserDtos.SubjectRequest(" ")));
        service.deleteSubject(uid, added.id());
        assertThrows(BizException.class, () -> service.requireUser("missing"));
    }

    /** 科目表伪 Mapper：selectCount 固定 0，避免预置科目干扰“新增科目”路径。 */
    static class SubjectRepo extends ServiceCoverageTest.Repo {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            if ("selectCount".equals(method.getName())) return 0L;
            return super.invoke(proxy, method, args);
        }
    }

    static class PomoRepo extends ServiceCoverageTest.Repo {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            if ("selectOne".equals(method.getName())) {
                for (Object row : rows.values()) {
                    if (row instanceof PomodoroSessionEntity s
                            && ("RUNNING".equals(s.getStatus()) || "PAUSED".equals(s.getStatus()))) {
                        return s;
                    }
                }
                return null;
            }
            return super.invoke(proxy, method, args);
        }
    }

    @Test
    void changePasswordAndPomodoroLifecycle() {
        UserService service = userService(new ServiceCoverageTest.Repo(), new ServiceCoverageTest.Repo());
        String uid = register(service);
        assertThrows(BizException.class, () -> service.changePassword(uid,
                new UserDtos.PasswordRequest("Wrong1234", "NewPassword123")));
        service.changePassword(uid, new UserDtos.PasswordRequest("Password123", "NewPassword123"));

        BusinessClock clock = new BusinessClock(4, proxy(UserMapper.class, new ServiceCoverageTest.Repo()));
        PomoRepo sessions = new PomoRepo();
        TodoService todos = new TodoService(proxy(TodoTaskMapper.class, new ServiceCoverageTest.Repo()), clock);
        PomodoroService pomodoro = new PomodoroService(
                proxy(PomodoroSessionMapper.class, sessions), service, todos, clock);

        assertEquals(25, pomodoro.config(uid).pomodoroMinutes());
        assertEquals(50, pomodoro.updateConfig(uid,
                new PomodoroDtos.ConfigRequest(50, 10, 20, 5)).pomodoroMinutes());
        assertThrows(BizException.class, () -> pomodoro.updateConfig(uid,
                new PomodoroDtos.ConfigRequest(0, null, null, null)));

        sessions.suppressList = true;
        PomodoroDtos.SessionVO started = pomodoro.start(uid, new PomodoroDtos.StartRequest("数学", null, 50));
        sessions.suppressList = false;
        assertEquals("RUNNING", started.status());
        assertEquals(3000L, started.plannedSeconds());
        assertNotNull(pomodoro.running(uid));
        sessions.suppressList = true;
        assertThrows(BizException.class, () -> pomodoro.start(uid,
                new PomodoroDtos.StartRequest("数学", null, 181)));
        sessions.suppressList = false;

        assertEquals("PAUSED", pomodoro.pause(uid, started.id()).status());
        assertEquals("RUNNING", pomodoro.resume(uid, started.id()).status());
        PomodoroDtos.SessionVO finished = pomodoro.finish(uid, started.id());
        assertTrue(Set.of("DONE", "PARTIAL").contains(finished.status()));
        assertEquals(1, pomodoro.sessions(uid, LocalDate.now().minusDays(1), LocalDate.now().plusDays(1)).size());
        assertTrue(pomodoro.board(uid).totalSessions() >= 1);

        sessions.suppressList = true;
        PomodoroDtos.SessionVO second = pomodoro.start(uid, new PomodoroDtos.StartRequest("英语", null, 25));
        sessions.suppressList = false;
        assertEquals("ABANDONED", pomodoro.abandon(uid, second.id()).status());
    }
}
