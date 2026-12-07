package com.yantuji.module.stats.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.dailystats.DailyStat;
import com.yantuji.dailystats.DailyStatsService;
import com.yantuji.dailystats.RawDataRepository;
import com.yantuji.dailystats.persistence.DailyStatEntity;
import com.yantuji.dailystats.persistence.DailyStatMapper;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DailyStatsAggregator {

    private final RawDataRepository rawData;
    private final DailyStatMapper mapper;
    private final UserService userService;
    private final BusinessClock clock;
    private final DailyStatsService service = new DailyStatsService();

    public DailyStatsAggregator(RawDataRepository rawData, DailyStatMapper mapper,
                                UserService userService, BusinessClock clock) {
        this.rawData = rawData;
        this.mapper = mapper;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional
    public DailyStatsService.Result aggregate(String userId, LocalDate bizDate) {
        UserEntity user = userService.requireUser(userId);
        List<String> subjects = user.getSubjects() == null
                ? List.of()
                : Arrays.stream(user.getSubjects().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toList());
        DailyStatsService.Result result = service.aggregate(
                userId, bizDate,
                rawData.pomodoros(userId), rawData.todos(userId),
                rawData.errors(userId), rawData.exams(userId),
                subjects, List.of(), clock.cutoverHour(userId));
        save(result.dailyStats());
        return result;
    }

    public List<DailyStatEntity> list(String userId, LocalDate from, LocalDate to) {
        return mapper.selectList(new LambdaQueryWrapper<DailyStatEntity>()
                .eq(DailyStatEntity::getUserId, userId)
                .ge(from != null, DailyStatEntity::getStudyDate, from)
                .le(to != null, DailyStatEntity::getStudyDate, to)
                .orderByAsc(DailyStatEntity::getStudyDate));
    }

    private void save(List<DailyStat> stats) {
        for (DailyStat stat : stats) {
            DailyStatEntity entity = mapper.selectOne(new LambdaQueryWrapper<DailyStatEntity>()
                    .eq(DailyStatEntity::getUserId, stat.userId())
                    .eq(DailyStatEntity::getStudyDate, stat.studyDate()));
            if (entity == null) {
                entity = new DailyStatEntity();
                entity.setCreatedAt(LocalDateTime.now().withNano(0));
            }
            entity.setUserId(stat.userId());
            entity.setStudyDate(stat.studyDate());
            entity.setTotalSeconds(stat.totalSeconds());
            entity.setTaskTotal(stat.taskTotal());
            entity.setTaskDone(stat.taskDone());
            entity.setErrorNew(stat.errorNew());
            entity.setExamRate(stat.examRate());
            if (entity.getId() == null) {
                mapper.insert(entity);
            } else {
                mapper.updateById(entity);
            }
        }
    }
}
