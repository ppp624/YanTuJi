package com.yantuji.module.stats.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.module.pomodoro.entity.PomodoroSessionEntity;
import com.yantuji.module.pomodoro.mapper.PomodoroSessionMapper;
import com.yantuji.module.stats.dto.StatsDtos;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 可视化大盘：科目时长占比、7/30 日趋势、日历热力图与连续打卡提示。 */
@Service
public class DashboardService {

    private static final Set<String> EFFECTIVE = Set.of("DONE", "PARTIAL");

    private final PomodoroSessionMapper mapper;
    private final BusinessClock clock;

    public DashboardService(PomodoroSessionMapper mapper, BusinessClock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    public StatsDtos.DashboardVO dashboard(String userId, int days) {
        int window = days <= 0 ? 30 : Math.min(days, 366);
        LocalDate today = clock.today(userId);
        List<PomodoroSessionEntity> sessions = mapper.selectList(
                new LambdaQueryWrapper<PomodoroSessionEntity>()
                        .eq(PomodoroSessionEntity::getUserId, userId)
                        .eq(PomodoroSessionEntity::getDeleted, 0)
                        .in(PomodoroSessionEntity::getStatus, EFFECTIVE));
        List<SessionPoint> points = sessions.stream()
                .filter(s -> s.getStartTime() != null)
                .map(s -> new SessionPoint(
                        clock.of(s.getStartTime(), userId),
                        s.getSubject() == null ? "未分类" : s.getSubject(),
                        s.getActualSeconds() == null ? 0L : s.getActualSeconds()))
                .toList();
        return build(today, points, window);
    }

    public record SessionPoint(LocalDate date, String subject, long seconds) {
    }

    /** 纯函数，便于离线测试热力图与断卡口径。 */
    public static StatsDtos.DashboardVO build(LocalDate today, List<SessionPoint> points, int days) {
        int window = days <= 0 ? 30 : Math.min(days, 366);
        LocalDate heatmapStart = today.minusDays(window - 1L);

        Map<LocalDate, Long> byDate = new LinkedHashMap<>();
        Map<String, Long> bySubject = new LinkedHashMap<>();
        long total = 0L;
        for (SessionPoint p : points) {
            if (p.date() == null || p.date().isBefore(heatmapStart) || p.date().isAfter(today)) {
                continue;
            }
            long seconds = Math.max(0L, p.seconds());
            byDate.merge(p.date(), seconds, Long::sum);
            bySubject.merge(p.subject() == null ? "未分类" : p.subject(), seconds, Long::sum);
            total += seconds;
        }

        final long totalSeconds = total;
        List<StatsDtos.SubjectSeconds> shares = bySubject.entrySet().stream()
                .map(e -> new StatsDtos.SubjectSeconds(e.getKey(), e.getValue(),
                        totalSeconds == 0 ? 0d
                                : Math.round(e.getValue() * 10000d / totalSeconds) / 100d))
                .sorted(Comparator.comparingLong(StatsDtos.SubjectSeconds::seconds).reversed())
                .toList();

        long max = byDate.values().stream().mapToLong(Long::longValue).max().orElse(0L);
        List<StatsDtos.HeatmapCell> heatmap = new ArrayList<>();
        for (int i = window - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            long seconds = byDate.getOrDefault(date, 0L);
            heatmap.add(new StatsDtos.HeatmapCell(date, seconds, level(seconds, max)));
        }

        int streak = streakDays(today, byDate);
        boolean broken = streak == 0;
        int brokenDays = broken ? brokenDays(today, byDate) : 0;
        String hint = hint(streak, broken, brokenDays);

        return new StatsDtos.DashboardVO(today, shares,
                trend(today, 7, byDate), trend(today, 30, byDate), heatmap,
                streak, broken, brokenDays, hint);
    }

    private static List<StatsDtos.TrendPoint> trend(LocalDate today, int days,
                                                    Map<LocalDate, Long> byDate) {
        List<StatsDtos.TrendPoint> result = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            result.add(new StatsDtos.TrendPoint(date, byDate.getOrDefault(date, 0L)));
        }
        return List.copyOf(result);
    }

    private static int level(long seconds, long max) {
        if (seconds <= 0 || max <= 0) {
            return 0;
        }
        double ratio = (double) seconds / max;
        if (ratio >= 0.75d) return 4;
        if (ratio >= 0.5d) return 3;
        if (ratio >= 0.25d) return 2;
        return 1;
    }

    private static int streakDays(LocalDate today, Map<LocalDate, Long> byDate) {
        LocalDate cursor = seconds(today, byDate) > 0 ? today : today.minusDays(1);
        int streak = 0;
        while (seconds(cursor, byDate) > 0) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private static int brokenDays(LocalDate today, Map<LocalDate, Long> byDate) {
        if (seconds(today, byDate) > 0) {
            return 0;
        }
        LocalDate latest = null;
        for (LocalDate date : byDate.keySet()) {
            if (seconds(date, byDate) > 0 && (latest == null || date.isAfter(latest))) {
                latest = date;
            }
        }
        return latest == null ? 0 : (int) (today.toEpochDay() - latest.toEpochDay());
    }

    private static long seconds(LocalDate date, Map<LocalDate, Long> byDate) {
        return byDate.getOrDefault(date, 0L);
    }

    private static String hint(int streak, boolean broken, int brokenDays) {
        if (!broken) {
            return "连续打卡 " + streak + " 天，保持节奏";
        }
        if (brokenDays <= 0) {
            return "还没有打卡记录，先完成一个番茄吧";
        }
        if (brokenDays == 1) {
            return "昨日有学习，今天还没打卡，别断在最后一步";
        }
        return "已断卡 " + brokenDays + " 天，今天补一个番茄就能重启";
    }
}
