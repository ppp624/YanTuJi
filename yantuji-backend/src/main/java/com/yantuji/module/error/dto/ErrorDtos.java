package com.yantuji.module.error.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ErrorDtos {

    private ErrorDtos() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 64) String subject,
            @NotBlank @Size(max = 128) String chapter,
            @Size(max = 255) String reason,
            String difficulty,
            LocalDate nextReviewDate) {
    }

    public record UpdateRequest(
            @Size(max = 200) String title,
            String subject,
            String chapter,
            String reason,
            String difficulty,
            LocalDate nextReviewDate) {
    }

    public record ErrorVO(
            Long id,
            String title,
            String subject,
            String chapter,
            String reason,
            String difficulty,
            LocalDate nextReviewDate,
            boolean due,
            LocalDateTime createdAt) {
    }

    public record GenerateResult(int created, int dueTotal) {
    }
}
