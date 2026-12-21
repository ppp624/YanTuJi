package com.yantuji.module.stats.dto;

import java.time.LocalDate;
import java.util.List;

public final class StatsDtos {

    private StatsDtos() {
    }

    public record OverviewVO(
            LocalDate studyDate,
            long todaySeconds,
            int todayTotal,
            int todayDone,
            double completionRate,
            int streakDays,
            Long daysToExam) {
    }

    public record DailyVO(
            LocalDate studyDate,
            long totalSeconds,
            int taskTotal,
            int taskDone,
            int errorNew,
            Double examRate) {
    }

    public record SubjectSeconds(String subject, long seconds, double percent) {
    }

    public record TrendPoint(LocalDate date, long seconds) {
    }

    public record HeatmapCell(LocalDate date, long seconds, int level) {
    }

    public record DashboardVO(
            LocalDate studyDate,
            List<SubjectSeconds> subjectShares,
            List<TrendPoint> trend7,
            List<TrendPoint> trend30,
            List<HeatmapCell> heatmap,
            int streakDays,
            boolean broken,
            int brokenDays,
            String checkinHint) {
    }

    /** 成就徽章：current 已封顶到 target，前端只做百分比与解锁态展示。 */
    public record AchievementVO(
            String code,
            String name,
            String description,
            String icon,
            boolean unlocked,
            int current,
            int target) {
    }
}
