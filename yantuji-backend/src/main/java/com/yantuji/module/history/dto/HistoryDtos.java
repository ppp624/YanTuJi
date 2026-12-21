package com.yantuji.module.history.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class HistoryDtos {

    private HistoryDtos() {
    }

    public record HistoryQuery(
            LocalDate from,
            LocalDate to,
            String severity,
            String ruleCode,
            @Min(1) int page,
            @Min(1) @Max(100) int size) {
    }

    public record HistoryVO(
            Long id,
            String ruleCode,
            LocalDate studyDate,
            String scopeKey,
            String severity,
            String message,
            String evidenceJson,
            LocalDateTime generatedAt) {
    }

    public record HistoryPage(
            List<HistoryVO> items,
            long total,
            int page,
            int size) {
    }
}
