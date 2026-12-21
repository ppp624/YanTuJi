package com.yantuji.module.user;

import com.yantuji.common.BizException;
import com.yantuji.module.user.dto.UserDtos;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.SubjectMapper;
import com.yantuji.module.user.mapper.UserMapper;
import com.yantuji.module.user.service.UserService;
import com.yantuji.security.JwtUtil;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 主题配置与引导状态必须能从 PUT 写入、GET 原样读回，且拒绝非法值。 */
class UserProfileThemeTest {

    private static final String USER = "u-theme";

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static UserService service(UserEntity user) {
        UserMapper userMapper = proxy(UserMapper.class, (p, method, args) -> {
            if ("selectById".equals(method.getName())) return user;
            if ("updateById".equals(method.getName())) return 1;
            return null;
        });
        SubjectMapper subjectMapper = proxy(SubjectMapper.class,
                (p, method, args) -> List.of());
        return new UserService(userMapper, subjectMapper,
                new JwtUtil("theme-test-secret-key-2026-yantuji", 168));
    }

    private static UserEntity user() {
        UserEntity user = new UserEntity();
        user.setId(USER);
        user.setUsername("demo");
        user.setRole("USER");
        user.setDeleted(0);
        user.setThemeMode("light");
        user.setThemeColor("#4F46E5");
        user.setOnboardingDone(0);
        return user;
    }

    private static UserDtos.ProfileRequest request(String mode, String color, Boolean done) {
        return new UserDtos.ProfileRequest(null, null, null, null, null,
                null, null, null, null, null, null, mode, color, done);
    }

    @Test
    void themeFieldsRoundTripThroughProfile() {
        UserEntity user = user();
        UserService service = service(user);

        UserDtos.UserVO saved = service.updateProfile(USER, request("DARK", "#1d4ed8", true));
        assertEquals("dark", saved.themeMode());
        assertEquals("#1D4ED8", saved.themeColor());
        assertTrue(saved.onboardingDone());

        UserDtos.UserVO loaded = service.profile(USER);
        assertEquals("dark", loaded.themeMode());
        assertEquals("#1D4ED8", loaded.themeColor());
        assertTrue(loaded.onboardingDone());
    }

    @Test
    void invalidThemeInputsAreRejected() {
        UserService service = service(user());

        assertThrows(BizException.class,
                () -> service.updateProfile(USER, request("night", null, null)));
        assertThrows(BizException.class,
                () -> service.updateProfile(USER, request(null, "red", null)));
        assertFalse(service.profile(USER).onboardingDone());
    }
}
