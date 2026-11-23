package com.yantuji.dailystats;

import java.time.LocalDate;

public record Todo(String userId, String subject, LocalDate studyDate, boolean done) {
}
