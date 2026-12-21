package com.yantuji.module.pomodoro;

import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.module.pomodoro.dto.PomodoroDtos;
import com.yantuji.module.pomodoro.entity.PomodoroSessionEntity;
import com.yantuji.module.pomodoro.mapper.PomodoroSessionMapper;
import com.yantuji.module.pomodoro.service.PomodoroService;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import com.yantuji.module.todo.service.TodoService;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.SubjectMapper;
import com.yantuji.module.user.mapper.UserMapper;
import com.yantuji.module.user.service.UserService;
import com.yantuji.security.JwtUtil;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 番茄预设：单次 plannedMinutes 只影响本次会话，不改动用户账号里的番茄参数。 */
class PomodoroStartPresetTest {

    private static final String USER = "u-preset";
    private static final String JWT_SECRET = "preset-test-secret-key-2026-yantuji";

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static UserMapper fakeUserMapper(UserEntity user) {
        return proxy(UserMapper.class, (p, method, args) -> {
            if ("selectById".equals(method.getName())) return user;
            if ("updateById".equals(method.getName())) return 1;
            return null;
        });
    }

    private static SubjectMapper fakeSubjectMapper() {
        return proxy(SubjectMapper.class, (p, method, args) -> List.of());
    }

    private static TodoTaskMapper fakeTodoMapper() {
        return proxy(TodoTaskMapper.class, (p, method, args) -> null);
    }

    private static PomodoroSessionMapper fakeSessionMapper(
            AtomicReference<PomodoroSessionEntity> captured) {
        return proxy(PomodoroSessionMapper.class, (p, method, args) -> {
            switch (method.getName()) {
                case "selectList":
                    return List.of();
                case "selectOne":
                case "selectById":
                    return null;
                case "insert":
                    captured.set((PomodoroSessionEntity) args[0]);
                    return 1;
                case "updateById":
                    return 1;
                default:
                    return null;
            }
        });
    }

    private static PomodoroService service(UserEntity user,
                                           AtomicReference<PomodoroSessionEntity> captured) {
        UserMapper userMapper = fakeUserMapper(user);
        BusinessClock clock = new BusinessClock(4, userMapper);
        UserService userService = new UserService(userMapper, fakeSubjectMapper(),
                new JwtUtil(JWT_SECRET, 168));
        TodoService todoService = new TodoService(fakeTodoMapper(), clock);
        return new PomodoroService(fakeSessionMapper(captured), userService, todoService, clock);
    }

    private static UserEntity userWithDefaultMinutes(int minutes) {
        UserEntity user = new UserEntity();
        user.setId(USER);
        user.setDeleted(0);
        user.setPomodoroMinutes(minutes);
        return user;
    }

    @Test
    void presetMinutesOverrideUserConfigForOneSessionOnly() {
        UserEntity user = userWithDefaultMinutes(25);
        AtomicReference<PomodoroSessionEntity> captured = new AtomicReference<>();

        service(user, captured).start(USER,
                new PomodoroDtos.StartRequest("数学", null, 50));

        assertEquals(50L * 60L, captured.get().getPlannedSeconds());
        assertEquals(25, user.getPomodoroMinutes());
    }

    @Test
    void missingPresetFallsBackToConfiguredMinutes() {
        UserEntity user = userWithDefaultMinutes(30);
        AtomicReference<PomodoroSessionEntity> captured = new AtomicReference<>();

        service(user, captured).start(USER,
                new PomodoroDtos.StartRequest("数学", null, null));

        assertEquals(30L * 60L, captured.get().getPlannedSeconds());
    }

    @Test
    void invalidPresetMinutesAreRejected() {
        PomodoroService service = service(userWithDefaultMinutes(25), new AtomicReference<>());

        assertThrows(BizException.class, () -> service.start(USER,
                new PomodoroDtos.StartRequest("数学", null, 0)));
        assertThrows(BizException.class, () -> service.start(USER,
                new PomodoroDtos.StartRequest("数学", null, 181)));
    }
}
