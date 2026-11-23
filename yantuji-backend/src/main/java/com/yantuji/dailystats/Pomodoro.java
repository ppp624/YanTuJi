package com.yantuji.dailystats;

import java.time.LocalDateTime;

public record Pomodoro(String userId, String subject, LocalDateTime startedAt, long actualSeconds) {
}
