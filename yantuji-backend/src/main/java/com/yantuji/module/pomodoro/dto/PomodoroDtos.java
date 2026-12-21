package com.yantuji.module.pomodoro.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class PomodoroDtos {

    private PomodoroDtos() {
    }

    public record StartRequest(@NotBlank String subject, Long taskId,
                               @Min(1) @Max(180) Integer plannedMinutes) {
    }

    public record ConfigRequest(
            Integer pomodoroMinutes,
            Integer shortBreakMinutes,
            Integer longBreakMinutes,
            Integer longBreakCycle) {
    }

    public record ConfigVO(
            Integer pomodoroMinutes,
            Integer shortBreakMinutes,
            Integer longBreakMinutes,
            Integer longBreakCycle) {
    }

    public record SessionVO(
            Long id,
            String subject,
            Long taskId,
            Long stageId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Long plannedSeconds,
            Long actualSeconds,
            Long pauseSeconds,
            String status,
            Integer anomaly,
            LocalDate studyDate) {
    }

    public record BoardVO(
            long todaySeconds,
            long weekSeconds,
            long monthSeconds,
            int effectiveCount,
            long averageSeconds,
            List<DailyPoint> dailyPoints,
            int totalSessions) {
    }

    public record DailyPoint(LocalDate date, long seconds, int count) {
    }
}
