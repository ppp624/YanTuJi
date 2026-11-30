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
}
