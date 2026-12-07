package com.yantuji.diagnose;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.dailystats.DailyStat;
import com.yantuji.dailystats.DailyStatsService;
import com.yantuji.dailystats.RawDataRepository;
import com.yantuji.dailystats.persistence.DailyStatEntity;
import com.yantuji.dailystats.persistence.DailyStatMapper;
import com.yantuji.diagnose.persistence.DbRuleLoader;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DiagnoseOrchestrator {

    private final DailyStatsService dailyStatsService = new DailyStatsService();
    private final RawDataRepository rawData;
    private final DbRuleLoader ruleLoader;
    private final DiagnosisEngine engine;
    private final DailyStatMapper dailyStatMapper;
    private final DiagnoseProperties properties;
    private final BusinessClock clock;

    public DiagnoseOrchestrator(RawDataRepository rawData, DbRuleLoader ruleLoader,
                                DiagnosisEngine engine, DailyStatMapper dailyStatMapper,
                                DiagnoseProperties properties, BusinessClock clock) {
        this.rawData = rawData;
        this.ruleLoader = ruleLoader;
        this.engine = engine;
        this.dailyStatMapper = dailyStatMapper;
        this.properties = properties;
        this.clock = clock;
    }

    public List<DiagnosisResult> run(String userId, LocalDate bizDate) {
        DailyStatsService.Result aggregated = dailyStatsService.aggregate(
                userId, bizDate,
                rawData.pomodoros(userId), rawData.todos(userId),
                rawData.errors(userId), rawData.exams(userId),
                properties.subjects(), properties.chapterKeys(), clock.cutoverHour(userId));

        saveDailyStats(aggregated.dailyStats());

        return engine.evaluate(ruleLoader.load(), aggregated.window(), bizDate, userId);
    }

    private void saveDailyStats(List<DailyStat> stats) {
        for (DailyStat stat : stats) {
            DailyStatEntity entity = dailyStatMapper.selectOne(new LambdaQueryWrapper<DailyStatEntity>()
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
                dailyStatMapper.insert(entity);
            } else {
                dailyStatMapper.updateById(entity);
            }
        }
    }
}
