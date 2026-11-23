package com.yantuji.dailystats;

import java.time.LocalDateTime;

public record Exam(String userId, String subject, int score, int fullScore,
                   LocalDateTime takenAt, int seq) {
}
