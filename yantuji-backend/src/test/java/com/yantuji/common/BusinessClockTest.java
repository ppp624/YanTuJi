package com.yantuji.common;

import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * BR-01：业务日切分由全局默认值改为「按用户配置」（sys_user.cutover_hour）。
 *
 * 这里用 JDK 动态代理伪造 Mapper：不启动 Spring 上下文、不引入第三方 mock 框架，
 * 保证测试在任何机器上离线可跑（hermetic）。
 */
class BusinessClockTest {

    private static final LocalDateTime MOMENT = LocalDateTime.of(2026, 11, 30, 5, 0);

    /** key = userId；value = 库里的 cutover_hour（null 表示该列为空）。 */
    private static UserMapper fakeMapper(Map<String, Integer> cutoverByUser) {
        return (UserMapper) Proxy.newProxyInstance(
                BusinessClockTest.class.getClassLoader(),
                new Class<?>[]{UserMapper.class},
                (proxy, method, args) -> {
                    if ("selectById".equals(method.getName())
                            && args != null && args.length == 1 && args[0] != null) {
                        String id = args[0].toString();
                        if (cutoverByUser.containsKey(id)) {
                            UserEntity user = new UserEntity();
                            user.setId(id);
                            user.setCutoverHour(cutoverByUser.get(id));
                            return user;
                        }
                    }
                    return null;
                });
    }

    @Test
    void fallsBackToGlobalDefaultForMissingOrBlankUser() {
        Map<String, Integer> users = new HashMap<>();
        users.put("u-empty-column", null);          // 用户存在但 cutover_hour 为空
        BusinessClock clock = new BusinessClock(4, fakeMapper(users));

        assertEquals(4, clock.cutoverHour(null));
        assertEquals(4, clock.cutoverHour("   "));
        assertEquals(4, clock.cutoverHour("u-not-found"));
        assertEquals(4, clock.cutoverHour("u-empty-column"));
        assertEquals(LocalDate.of(2026, 11, 30), clock.of(MOMENT, "u-not-found"));
    }

    @Test
    void perUserCutoverChangesBusinessDateAttribution() {
        BusinessClock clock = new BusinessClock(4, fakeMapper(Map.of("u-late", 6)));

        assertEquals(4, clock.cutoverHour("u-default"));
        assertEquals(6, clock.cutoverHour("u-late"));
        // 05:00 已越过默认 4 点日切，但对 6 点日切的用户仍算前一天
        assertEquals(LocalDate.of(2026, 11, 30), clock.of(MOMENT));
        assertEquals(LocalDate.of(2026, 11, 30), clock.of(MOMENT, "u-default"));
        assertEquals(LocalDate.of(2026, 11, 29), clock.of(MOMENT, "u-late"));
    }

    @Test
    void cutoverZeroKeepsCalendarDateAsBusinessDate() {
        BusinessClock clock = new BusinessClock(4, fakeMapper(Map.of("u-midnight", 0)));
        LocalDateTime early = LocalDateTime.of(2026, 11, 30, 0, 30);

        assertEquals(0, clock.cutoverHour("u-midnight"));
        assertEquals(LocalDate.of(2026, 11, 30), clock.of(early, "u-midnight"));
        assertEquals(LocalDate.of(2026, 11, 29), clock.of(early));
    }

    @Test
    void invalidStoredCutoverFailsFastInsteadOfSilentlyUsed() {
        BusinessClock clock = new BusinessClock(4, fakeMapper(Map.of("u-corrupt", 24)));

        assertEquals(24, clock.cutoverHour("u-corrupt"));
        assertThrows(IllegalArgumentException.class, () -> clock.of(MOMENT, "u-corrupt"));
    }
}
