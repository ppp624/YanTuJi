package com.yantuji.module.exam.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ExamDtos {

    private ExamDtos() {
    }

    public record CreateRequest(
            @NotBlank String subject,
            @Size(max = 128) String paperName,
            @NotNull @Min(0) Integer score,
            @NotNull @Min(1) Integer fullScore,
            @NotNull LocalDate examDate,
            LocalDateTime examTime) {
    }

    public record UpdateRequest(
            String subject,
            @Size(max = 128) String paperName,
            Integer score,
            Integer fullScore,
            LocalDate examDate,
            LocalDateTime examTime) {
    }

    public record ExamVO(
            Long id,
            String subject,
            String paperName,
            int score,
            int fullScore,
            double rate,
            LocalDate examDate,
            LocalDateTime examTime,
            int seq) {
    }
}
