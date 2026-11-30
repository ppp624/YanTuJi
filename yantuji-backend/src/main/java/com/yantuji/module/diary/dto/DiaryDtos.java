package com.yantuji.module.diary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class DiaryDtos {

    private DiaryDtos() {
    }

    public record CreateRequest(
            LocalDate studyDate,
            String subject,
            @NotBlank @Size(max = 200, message = "心得不超过 200 字") String content) {
    }

    public record UpdateRequest(
            LocalDate studyDate,
            String subject,
            @Size(max = 200, message = "心得不超过 200 字") String content,
            Integer archived) {
    }

    public record DiaryVO(
            Long id,
            LocalDate studyDate,
            String subject,
            String content,
            Long stageId,
            boolean archived,
            java.time.LocalDateTime createdAt) {
    }

    public record DraftVO(
            LocalDate studyDate,
            String content,
            long pomodoroSeconds,
            List<String> doneTodos) {
    }
}
