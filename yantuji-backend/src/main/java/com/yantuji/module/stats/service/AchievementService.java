package com.yantuji.module.stats.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.module.error.entity.ErrorBookEntity;
import com.yantuji.module.error.mapper.ErrorBookMapper;
import com.yantuji.module.exam.entity.ExamBookEntity;
import com.yantuji.module.exam.mapper.ExamBookMapper;
import com.yantuji.module.exam.service.ExamBookService;
import com.yantuji.module.pomodoro.entity.PomodoroSessionEntity;
import com.yantuji.module.pomodoro.mapper.PomodoroSessionMapper;
import com.yantuji.module.stats.dto.StatsDtos;
import com.yantuji.module.todo.entity.TodoTaskEntity;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 成就徽章：只读取已有数据，按业务日计算，不新增成就表。 */
@Service
public class AchievementService {

    private static final Set<String> EFFECTIVE = Set.of("DONE", "PARTIAL");

    private final PomodoroSessionMapper sessionMapper;
    private final ExamBookMapper examMapper;
    private final ErrorBookMapper errorMapper;
    private final TodoTaskMapper todoMapper;
    private final BusinessClock clock;

    public AchievementService(PomodoroSessionMapper sessionMapper, ExamBookMapper examMapper,
                              ErrorBookMapper errorMapper, TodoTaskMapper todoMapper,
                              BusinessClock clock) {
        this.sessionMapper = sessionMapper;
        this.examMapper = examMapper;
        this.errorMapper = errorMapper;
        this.todoMapper = todoMapper;
        this.clock = clock;
    }

    public List<StatsDtos.AchievementVO> list(String userId) {
        LocalDate today = clock.today(userId);
        List<PomodoroSessionEntity> sessions = sessionMapper.selectList(
                new LambdaQueryWrapper<PomodoroSessionEntity>()
                        .eq(PomodoroSessionEntity::getUserId, userId)
                        .eq(PomodoroSessionEntity::getDeleted, 0)
                        .in(PomodoroSessionEntity::getStatus, EFFECTIVE));
        List<DashboardService.SessionPoint> points = sessions.stream()
                .filter(s -> s.getStartTime() != null)
                .map(s -> new DashboardService.SessionPoint(
                        clock.of(s.getStartTime(), userId),
                        s.getSubject(),
                        s.getActualSeconds() == null ? 0L : s.getActualSeconds()))
                .toList();
        int streak = DashboardService.build(today, points, 30).streakDays();
        int todaySessions = (int) sessions.stream()
                .filter(s -> s.getStartTime() != null
                        && today.equals(clock.of(s.getStartTime(), userId)))
                .count();

        List<ExamBookEntity> exams = examMapper.selectList(
                new LambdaQueryWrapper<ExamBookEntity>()
                        .eq(ExamBookEntity::getUserId, userId)
                        .orderByAsc(ExamBookEntity::getExamTime));
        double latest = exams.isEmpty() ? 0d : rate(exams.get(exams.size() - 1));
        // 只有一次模考时没有“进步”可比，避免首考就误解锁。
        double previous = exams.size() < 2 ? latest : rate(exams.get(exams.size() - 2));

        int clearedErrors = count(errorMapper.selectCount(
                new LambdaQueryWrapper<ErrorBookEntity>()
                        .eq(ErrorBookEntity::getUserId, userId)
                        .eq(ErrorBookEntity::getDeleted, 1)));
        int doneTasks = count(todoMapper.selectCount(
                new LambdaQueryWrapper<TodoTaskEntity>()
                        .eq(TodoTaskEntity::getUserId, userId)
                        .eq(TodoTaskEntity::getStatus, "DONE")
                        .eq(TodoTaskEntity::getDeleted, 0)));
        return evaluate(streak, todaySessions, latest, previous, clearedErrors, doneTasks);
    }

    /** 纯函数，便于离线测试徽章阈值与封顶口径。 */
    public static List<StatsDtos.AchievementVO> evaluate(int streakDays, int todaySessions,
                                                         double latestRate, double previousRate,
                                                         int clearedErrors, int doneTasks) {
        int examGain = (int) Math.round((latestRate - previousRate) * 100d);
        List<StatsDtos.AchievementVO> badges = new ArrayList<>();
        badges.add(badge("streak_7", "连续打卡 7 天",
                "连续 7 个业务日有有效番茄记录", "Calendar", streakDays, 7));
        badges.add(badge("exam_progress", "模考进步",
                "最近一次模考得分率比上次提高至少 1 个百分点", "TrendCharts", examGain, 1));
        badges.add(badge("error_cleanup", "错题清理达人",
                "累计清理 10 道错题", "Delete", clearedErrors, 10));
        badges.add(badge("first_task", "迈出第一步",
                "完成第一个任务", "CircleCheck", doneTasks, 1));
        badges.add(badge("focus_rhythm", "专注节奏",
                "一个业务日内完成 4 个有效番茄", "Timer", todaySessions, 4));
        return List.copyOf(badges);
    }

    private static StatsDtos.AchievementVO badge(String code, String name, String description,
                                                 String icon, int current, int target) {
        int capped = Math.max(0, Math.min(current, target));
        return new StatsDtos.AchievementVO(code, name, description, icon,
                capped >= target, capped, target);
    }

    private static double rate(ExamBookEntity exam) {
        return ExamBookService.rate(exam.getScore(), exam.getFullScore());
    }

    private static int count(Long value) {
        return value == null ? 0 : value.intValue();
    }
}
