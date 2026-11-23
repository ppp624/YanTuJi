package com.yantuji.dailystats;

import java.time.LocalDateTime;

public record ErrorEntry(String userId, String subject, String chapter, LocalDateTime createdAt) {
}
