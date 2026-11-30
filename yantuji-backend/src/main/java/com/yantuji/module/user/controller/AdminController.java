package com.yantuji.module.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.R;
import com.yantuji.dailystats.persistence.DailyStatEntity;
import com.yantuji.dailystats.persistence.DailyStatMapper;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.UserMapper;
import com.yantuji.security.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserMapper userMapper;
    private final DailyStatMapper dailyStatMapper;

    public AdminController(UserMapper userMapper, DailyStatMapper dailyStatMapper) {
        this.userMapper = userMapper;
        this.dailyStatMapper = dailyStatMapper;
    }

    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        UserContext.requireAdmin();
        Long registered = userMapper.selectCount(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getDeleted, 0)
                .ne(UserEntity::getRole, "ADMIN"));
        var daily = dailyStatMapper.selectList(null);
        long totalSeconds = daily.stream()
                .mapToLong(e -> e.getTotalSeconds() == null ? 0L : e.getTotalSeconds())
                .sum();
        long activeUsers = daily.stream()
                .map(DailyStatEntity::getUserId)
                .distinct()
                .count();
        return R.ok(Map.of(
                "registeredUsers", registered == null ? 0L : registered,
                "activeUsers", activeUsers,
                "totalStudySeconds", totalSeconds,
                "dailyStatRecords", daily.size()));
    }
}
