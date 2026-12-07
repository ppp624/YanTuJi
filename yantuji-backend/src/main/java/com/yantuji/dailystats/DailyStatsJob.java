package com.yantuji.dailystats;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.module.error.service.ErrorReviewTodoService;
import com.yantuji.module.stats.service.DailyStatsAggregator;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.UserMapper;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

import java.time.LocalDateTime;

public class DailyStatsJob extends QuartzJobBean {

    @Autowired
    private DailyStatsAggregator aggregator;

    @Autowired
    private BusinessClock clock;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ErrorReviewTodoService errorReviewTodos;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        LocalDateTime now = LocalDateTime.now();
        userMapper.selectList(new LambdaQueryWrapper<UserEntity>()
                        .eq(UserEntity::getDeleted, 0))
                .forEach(user -> {
                    errorReviewTodos.generateDue(user.getId());
                    aggregator.aggregate(user.getId(), clock.of(now, user.getId()));
                });
    }
}
