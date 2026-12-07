package com.yantuji.module.todo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class TodoDtos {

    private TodoDtos() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 128) String title,
            @NotBlank String subject,
            LocalDate studyDate,
            LocalDate dueDate,
            String priority,
            Integer estimatedMinutes,
            String note,
            Long stageId,
            String source) {
    }

    public record UpdateRequest(
            String title,
            String subject,
            LocalDate studyDate,
            LocalDate dueDate,
            String priority,
            Integer estimatedMinutes,
            String note,
            Long stageId) {
    }

    public record StatusRequest(@NotBlank String status) {
    }

    public record BatchRequest(List<Long> ids, String status) {
    }

    public record MoveRequest(String direction) {
    }

    /** 学情诊断页一键生成复盘任务；ruleId 由服务端按诊断键稳定生成，重复点击幂等。 */
    public record DiagnoseRequest(
            @NotBlank String ruleCode,
            String scopeKey,
            String severity,
            @NotBlank String message,
            LocalDate studyDate,
            String subject,
            Integer estimatedMinutes) {
    }

    public record TodoVO(
            Long id,
            String title,
            String subject,
            LocalDate studyDate,
            LocalDate dueDate,
            String priority,
            Integer estimatedMinutes,
            String note,
            String status,
            Long stageId,
            String source,
            Integer sortOrder) {
    }

    public record TodoStats(
            int todayTotal,
            int todayDone,
            double todayCompletionRate,
            List<DailyPoint> weekTrend,
            List<SubjectShare> subjectShares) {
    }

    public record DailyPoint(LocalDate date, int total, int done) {
    }

    public record SubjectShare(String subject, int count) {
    }
}
