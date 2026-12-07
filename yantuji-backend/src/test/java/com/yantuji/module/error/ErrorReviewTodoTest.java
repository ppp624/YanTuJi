package com.yantuji.module.error;

import com.yantuji.common.BusinessClock;
import com.yantuji.module.error.entity.ErrorBookEntity;
import com.yantuji.module.error.mapper.ErrorBookMapper;
import com.yantuji.module.error.service.ErrorReviewTodoService;
import com.yantuji.module.todo.entity.TodoTaskEntity;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 错题到期生成复盘任务：用 JDK 动态代理伪造 Mapper，离线可跑。 */
class ErrorReviewTodoTest {

    private static final String USER = "u-1001";
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    private static BusinessClock fixedClock() {
        return new BusinessClock(4, null) {
            @Override
            public LocalDate today(String userId) {
                return TODAY;
            }

            @Override
            public int cutoverHour(String userId) {
                return 4;
            }
        };
    }

    private static ErrorBookMapper errorMapper(List<ErrorBookEntity> errors) {
        return (ErrorBookMapper) Proxy.newProxyInstance(
                ErrorReviewTodoTest.class.getClassLoader(),
                new Class<?>[]{ErrorBookMapper.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "selectList" -> new ArrayList<>(errors);
                    case "selectCount" -> (long) errors.size();
                    case "insert" -> 1;
                    case "updateById" -> 1;
                    default -> null;
                });
    }

    private static TodoTaskMapper todoMapper(List<TodoTaskEntity> tasks) {
        return (TodoTaskMapper) Proxy.newProxyInstance(
                ErrorReviewTodoTest.class.getClassLoader(),
                new Class<?>[]{TodoTaskMapper.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "selectList" -> new ArrayList<>(tasks);
                    case "selectCount" -> (long) tasks.size();
                    case "insert" -> {
                        TodoTaskEntity entity = (TodoTaskEntity) args[0];
                        entity.setId((long) tasks.size() + 1);
                        tasks.add(entity);
                        yield 1;
                    }
                    case "updateById" -> 1;
                    case "selectById" -> tasks.stream()
                            .filter(t -> t.getId().equals(args[0])).findFirst().orElse(null);
                    default -> null;
                });
    }

    private static ErrorBookEntity dueError() {
        ErrorBookEntity error = new ErrorBookEntity();
        error.setId(7L);
        error.setUserId(USER);
        error.setTitle("换元积分漏掉边界");
        error.setSubject("数学");
        error.setChapter("高数第3章");
        error.setReason("思路卡壳");
        error.setDifficulty("HARD");
        error.setNextReviewDate(TODAY.minusDays(1));
        error.setDeleted(0);
        return error;
    }

    @Test
    void dueErrorGeneratesExactlyOneReviewTodo() {
        List<ErrorBookEntity> errors = List.of(dueError());
        List<TodoTaskEntity> tasks = new ArrayList<>();
        ErrorReviewTodoService service = new ErrorReviewTodoService(
                errorMapper(errors), todoMapper(tasks), fixedClock());

        assertEquals(1, service.generateDue(USER));
        assertEquals(1, tasks.size());
        TodoTaskEntity task = tasks.get(0);
        assertEquals("ERROR|7|2026-12-01", task.getRuleId());
        assertEquals(TODAY.minusDays(1), task.getStudyDate());
        assertEquals("ERROR", task.getSource());
        assertEquals("HIGH", task.getPriority());
        assertTrue(task.getTitle().contains("换元积分漏掉边界"));

        assertEquals(0, service.generateDue(USER));
        assertEquals(1, tasks.size());
    }

    @Test
    void defaultReviewDateDependsOnDifficulty() {
        assertEquals(TODAY.plusDays(1),
                ErrorReviewTodoService.defaultReviewDate(TODAY, "HARD"));
        assertEquals(TODAY.plusDays(3),
                ErrorReviewTodoService.defaultReviewDate(TODAY, "MEDIUM"));
        assertEquals(TODAY.plusDays(7),
                ErrorReviewTodoService.defaultReviewDate(TODAY, "EASY"));
    }
}
