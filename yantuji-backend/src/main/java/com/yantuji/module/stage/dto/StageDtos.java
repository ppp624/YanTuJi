package com.yantuji.module.stage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class StageDtos {

    private StageDtos() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 64) String name,
            String type,
            LocalDate startDate,
            LocalDate endDate,
            Integer plannedMinutes,
            String goal) {
    }

    public record UpdateRequest(
            String name,
            String type,
            LocalDate startDate,
            LocalDate endDate,
            Integer plannedMinutes,
            String goal) {
    }

    public record StatusRequest(@NotBlank String status) {
    }

    public record BatchTodoRequest(
            @NotBlank String subject,
            Integer count,
            Integer minutesPerTask,
            String priority) {
    }

    public record StageVO(
            Long id,
            String name,
            String type,
            LocalDate startDate,
            LocalDate endDate,
            Integer plannedMinutes,
            String goal,
            String status,
            long investedMinutes,
            double timeProgress,
            double investProgress,
            double deviation,
            long remainingDailyMinutes,
            long daysLeft) {
    }

    public record StageSummaryVO(
            StageVO stage,
            int todoTotal,
            int todoDone,
            long pomodoroSeconds,
            int diaryCount,
            List<String> recentTodos) {
    }
}
