package com.yantuji.security;

import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwt;
    private final UserMapper userMapper;

    public AuthInterceptor(JwtUtil jwt, UserMapper userMapper) {
        this.jwt = jwt;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = jwt.parse(header.substring(7));
                String userId = claims.getSubject();
                UserEntity user = userMapper.selectById(userId);
                Integer version = claims.get("ver", Integer.class);
                if (user != null && version != null
                        && version == user.getTokenVersion()
                        && user.getDeleted() == 0) {
                    UserContext.set(userId);
                    UserContext.setAdmin("ADMIN".equalsIgnoreCase(user.getRole()));
                }
            } catch (Exception ignored) {
                UserContext.clear();
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
