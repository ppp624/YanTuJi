package com.yantuji.security;

import com.yantuji.common.BizException;

public final class UserContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(String userId) {
        CURRENT.set(userId);
    }

    public static String get() {
        return CURRENT.get();
    }

    public static String require() {
        String userId = CURRENT.get();
        if (userId == null || userId.isBlank()) {
            throw new BizException(401, "请先登录");
        }
        return userId;
    }

    public static String requireAdmin() {
        String userId = require();
        if (!"ADMIN".equals(ADMIN_FLAG.get())) {
            throw new BizException(403, "需要管理员权限");
        }
        return userId;
    }

    private static final ThreadLocal<String> ADMIN_FLAG = new ThreadLocal<>();

    public static void setAdmin(boolean admin) {
        ADMIN_FLAG.set(admin ? "ADMIN" : "USER");
    }

    public static void clear() {
        CURRENT.remove();
        ADMIN_FLAG.remove();
    }
}
