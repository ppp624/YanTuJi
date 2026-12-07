package com.yantuji.module.exam.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ExamDtos {

    private ExamDtos() {
    }

    public record CreateRequest(
            @NotBlank String subject,
            @NotNull @Min(0) Integer score,
            @NotNull @Min(1) Integer fullScore,
            @NotNull LocalDate examDate,
            LocalDateTime examTime) {
    }

    public record UpdateRequest(
            String subject,
            Integer score,
            Integer fullScore,
            LocalDate examDate,
            LocalDateTime examTime) {
    }

    public record ExamVO(
            Long id,
            String subject,
            int score,
            int fullScore,
            double rate,
            LocalDate examDate,
            LocalDateTime examTime,
            int seq) {
    }
}
