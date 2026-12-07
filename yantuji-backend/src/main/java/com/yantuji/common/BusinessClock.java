package com.yantuji.common;

import com.yantuji.diagnose.BusinessDate;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class BusinessClock {

    private final int cutoverHour;
    private final UserMapper userMapper;

    public BusinessClock(@Value("${yantuji.cutover-hour:4}") int cutoverHour, UserMapper userMapper) {
        this.cutoverHour = cutoverHour;
        this.userMapper = userMapper;
    }

    public LocalDate today() {
        return of(LocalDateTime.now());
    }

    public LocalDate today(String userId) {
        return of(LocalDateTime.now(), userId);
    }

    public LocalDate of(LocalDateTime moment) {
        return BusinessDate.of(moment, cutoverHour);
    }

    public LocalDate of(LocalDateTime moment, String userId) {
        return BusinessDate.of(moment, cutoverHour(userId));
    }

    public int cutoverHour() {
        return cutoverHour;
    }

    public int cutoverHour(String userId) {
        if (userId == null || userId.isBlank()) {
            return cutoverHour;
        }
        UserEntity user = userMapper.selectById(userId);
        Integer value = user == null ? null : user.getCutoverHour();
        return value == null ? cutoverHour : value;
    }
}
