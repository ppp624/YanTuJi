package com.yantuji.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class UserDtos {

    private UserDtos() {
    }

    public record RegisterRequest(
            @NotBlank String username,
            @NotBlank @Size(min = 8, message = "密码长度至少 8 位") String password,
            String nickname) {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(String token, String userId, String username, String role) {
    }

    public record PasswordRequest(
            @NotBlank String oldPassword,
            @NotBlank @Size(min = 8, message = "密码长度至少 8 位") String newPassword) {
    }

    public record ProfileRequest(
            String nickname,
            String targetSchool,
            String major,
            List<String> subjects,
            LocalDate examDate,
            Integer dailyGoalMinutes,
            Integer cutoverHour,
            Integer pomodoroMinutes,
            Integer shortBreakMinutes,
            Integer longBreakMinutes,
            Integer longBreakCycle,
            @Pattern(regexp = "light|dark", message = "主题模式只能是 light 或 dark") String themeMode,
            @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "主题色必须为 #RRGGBB") String themeColor,
            Boolean onboardingDone) {
    }

    /** 返回字段必须与 ProfileRequest 可写字段对称，否则设置页读回旧值。 */
    public record UserVO(
            String userId,
            String username,
            String nickname,
            String role,
            String targetSchool,
            String major,
            List<String> subjects,
            LocalDate examDate,
            Integer dailyGoalMinutes,
            Integer cutoverHour,
            Integer pomodoroMinutes,
            Integer shortBreakMinutes,
            Integer longBreakMinutes,
            Integer longBreakCycle,
            String themeMode,
            String themeColor,
            Boolean onboardingDone) {
    }

    public record SubjectRequest(@NotBlank String name) {
    }

    public record SubjectVO(Long id, String name, boolean preset) {
    }
}
