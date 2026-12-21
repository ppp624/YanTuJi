package com.yantuji.module.stats.controller;

import com.yantuji.common.BusinessClock;
import com.yantuji.common.R;
import com.yantuji.dailystats.persistence.DailyStatEntity;
import com.yantuji.module.stats.dto.StatsDtos;
import com.yantuji.module.stats.service.AchievementService;
import com.yantuji.module.stats.service.DailyStatsAggregator;
import com.yantuji.module.stats.service.DashboardService;
import com.yantuji.module.todo.dto.TodoDtos;
import com.yantuji.module.todo.service.TodoService;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.service.UserService;
import com.yantuji.security.UserContext;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final DailyStatsAggregator aggregator;
    private final TodoService todoService;
    private final UserService userService;
    private final BusinessClock clock;
    private final DashboardService dashboardService;
    private final AchievementService achievementService;

    public StatsController(DailyStatsAggregator aggregator, TodoService todoService,
                           UserService userService, BusinessClock clock,
                           DashboardService dashboardService,
                           AchievementService achievementService) {
        this.aggregator = aggregator;
        this.todoService = todoService;
        this.userService = userService;
        this.clock = clock;
        this.dashboardService = dashboardService;
        this.achievementService = achievementService;
    }

    @PostMapping("/daily/run")
    public R<Map<String, Object>> run(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        String userId = UserContext.require();
        LocalDate target = date == null ? clock.today(userId) : date;
        int count = aggregator.aggregate(userId, target).dailyStats().size();
        return R.ok(Map.of("studyDate", target.toString(), "count", count));
    }

    @GetMapping("/daily")
    public R<List<StatsDtos.DailyVO>> daily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        String userId = UserContext.require();
        List<DailyStatEntity> rows = aggregator.list(userId, from, to);
        return R.ok(rows.stream().map(e -> new StatsDtos.DailyVO(
                e.getStudyDate(),
                e.getTotalSeconds() == null ? 0L : e.getTotalSeconds(),
                e.getTaskTotal() == null ? 0 : e.getTaskTotal(),
                e.getTaskDone() == null ? 0 : e.getTaskDone(),
                e.getErrorNew() == null ? 0 : e.getErrorNew(),
                e.getExamRate())).toList());
    }

    @GetMapping("/dashboard")
    public R<StatsDtos.DashboardVO> dashboard(
            @RequestParam(required = false, defaultValue = "30") int days) {
        return R.ok(dashboardService.dashboard(UserContext.require(), days));
    }

    @GetMapping("/achievements")
    public R<List<StatsDtos.AchievementVO>> achievements() {
        return R.ok(achievementService.list(UserContext.require()));
    }

    @GetMapping("/overview")
    public R<StatsDtos.OverviewVO> overview() {
        String userId = UserContext.require();
        LocalDate today = clock.today(userId);
        List<DailyStatEntity> stats = aggregator.list(userId, null, today);
        Map<LocalDate, DailyStatEntity> byDate = new HashMap<>();
        stats.forEach(e -> byDate.put(e.getStudyDate(), e));

        DailyStatEntity todayStat = byDate.get(today);
        TodoDtos.TodoStats todoStats = todoService.stats(userId);
        LocalDate cursor = todayStat != null && todayStat.getTotalSeconds() != null
                && todayStat.getTotalSeconds() > 0 ? today : today.minusDays(1);
        int streak = 0;
        while (true) {
            DailyStatEntity day = byDate.get(cursor);
            if (day == null || day.getTotalSeconds() == null || day.getTotalSeconds() <= 0) {
                break;
            }
            streak++;
            cursor = cursor.minusDays(1);
        }

        UserEntity user = userService.requireUser(userId);
        Long daysToExam = user.getExamDate() == null ? null : ChronoUnit.DAYS.between(today, user.getExamDate());
        return R.ok(new StatsDtos.OverviewVO(
                today,
                todayStat == null || todayStat.getTotalSeconds() == null ? 0L : todayStat.getTotalSeconds(),
                todoStats.todayTotal(), todoStats.todayDone(), todoStats.todayCompletionRate(),
                streak, daysToExam));
    }
}
