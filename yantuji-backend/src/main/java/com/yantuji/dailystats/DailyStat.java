package com.yantuji.dailystats;

import java.time.LocalDate;

public record DailyStat(String userId, LocalDate studyDate, long totalSeconds,
                        int taskTotal, int taskDone, int errorNew, Double examRate) {
}
