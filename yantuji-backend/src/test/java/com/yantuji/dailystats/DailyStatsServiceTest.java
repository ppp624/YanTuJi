package com.yantuji.dailystats;

import com.yantuji.diagnose.DiagnosisEngine;
import com.yantuji.diagnose.DiagnosisResult;
import com.yantuji.diagnose.MetricSnapshot;
import com.yantuji.diagnose.ResultSink;
import com.yantuji.diagnose.RuleSet;
import com.yantuji.diagnose.SeedData;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DailyStatsServiceTest {

    private static final String USER = "u-1001";

    private static DailyStatsService.Result aggregateSeedData() {
        List<Pomodoro> pomodoros = new ArrayList<>();
        List<Todo> todos = new ArrayList<>();
        List<ErrorEntry> errors = new ArrayList<>();

        for (MetricSnapshot.DailyRow row : SeedData.allHitRows()) {
            pomodoros.add(new Pomodoro(USER, row.subject(), row.studyDate().atTime(10, 0),
                    Math.round(row.hours() * 3600.0d)));
            for (int i = 0; i < row.taskTotal(); i++) {
                todos.add(new Todo(USER, row.subject(), row.studyDate(), i < row.taskDone()));
            }
            row.chapterErrors().forEach((key, count) -> {
                String[] parts = key.split("\\|", 2);
                for (int i = 0; i < count; i++) {
                    errors.add(new ErrorEntry(USER, parts[0], parts[1],
                            row.studyDate().atTime(11, 0)));
                }
            });
        }

        List<Exam> exams = new ArrayList<>();
        for (MetricSnapshot.ExamPoint point : SeedData.allHitExams()) {
            exams.add(new Exam(USER, point.subject(), point.score(), point.fullScore(),
                    point.studyDate().atTime(9, 0), point.seq()));
        }

        return new DailyStatsService().aggregate(USER, SeedData.BIZ_DATE, pomodoros,
                todos, errors, exams, SeedData.SUBJECTS, SeedData.CHAPTER_KEYS);
    }

    @Test
    void dailyStatsFeedFourBuiltInRules() {
        DailyStatsService.Result result = aggregateSeedData();

        assertEquals(3, result.dailyStats().size());
        DiagnosisEngine engine = new DiagnosisEngine(new ResultSink.InMemory());
        List<DiagnosisResult> got = engine.evaluate(RuleSet.builtIn(), result.window(),
                SeedData.BIZ_DATE, USER);

        assertEquals(4, got.size());
        Set<String> codes = got.stream().map(DiagnosisResult::ruleCode).collect(Collectors.toSet());
        assertTrue(codes.containsAll(Set.of("HIGH_HOURS_LOW_DONE", "SUBJECT_SILENT",
                "CHAPTER_ERROR_PILE", "EXAM_RATE_DROP")));
    }

    @Test
    void aggregateDailyStatsTotals() {
        DailyStat day = aggregateSeedData().dailyStats().stream()
                .filter(d -> d.studyDate().equals(SeedData.BIZ_DATE))
                .findFirst().orElseThrow();

        assertEquals(23_400L, day.totalSeconds());
        assertEquals(12, day.taskTotal());
        assertEquals(4, day.taskDone());
        assertEquals(7, day.errorNew());
        assertEquals(0.60d, day.examRate(), 1e-9);
    }

    @Test
    void crossMidnightPomodoroBelongsToPreviousBusinessDate() {
        List<Pomodoro> pomodoros = List.of(new Pomodoro(USER, SeedData.MATH,
                SeedData.BIZ_DATE.plusDays(1).atTime(0, 30), 3600L));

        DailyStatsService.Result result = new DailyStatsService().aggregate(USER,
                SeedData.BIZ_DATE, pomodoros, List.of(), List.of(), List.of(),
                SeedData.SUBJECTS, SeedData.CHAPTER_KEYS);

        assertEquals(1, result.dailyStats().size());
        DailyStat day = result.dailyStats().get(0);
        assertEquals(SeedData.BIZ_DATE, day.studyDate());
        assertEquals(3600L, day.totalSeconds());
    }

    @Test
    void examRateUsesScoreRatio() {
        DailyStat day = aggregateSeedData().dailyStats().stream()
                .filter(d -> d.studyDate().equals(SeedData.BIZ_DATE))
                .findFirst().orElseThrow();

        assertEquals(0.60d, day.examRate(), 1e-9);
    }

    @Test
    void latestDailyExamRateIsReadyForDashboardCard() {
        LocalDate earlier = SeedData.BIZ_DATE.minusDays(1);
        List<Exam> exams = List.of(
                new Exam(USER, SeedData.MATH, 60, 100, earlier.atTime(9, 0), 1),
                new Exam(USER, SeedData.MATH, 80, 100, SeedData.BIZ_DATE.atTime(9, 0), 1),
                new Exam(USER, SeedData.MATH, 90, 100, SeedData.BIZ_DATE.atTime(10, 0), 2));

        List<DailyStat> days = new DailyStatsService().aggregate(USER, SeedData.BIZ_DATE,
                List.of(), List.of(), List.of(), exams,
                SeedData.SUBJECTS, SeedData.CHAPTER_KEYS).dailyStats();

        assertEquals(0.60d, days.get(0).examRate(), 1e-9);
        assertEquals(0.90d, days.get(1).examRate(), 1e-9);
        DailyStat latest = days.get(days.size() - 1);
        assertEquals(SeedData.BIZ_DATE, latest.studyDate());
        assertEquals(0.90d, latest.examRate(), 1e-9);
    }

    @Test
    void recordsOfOtherUsersAreIgnored() {
        List<Pomodoro> pomodoros = List.of(
                new Pomodoro("another-user", SeedData.MATH,
                        SeedData.BIZ_DATE.atTime(10, 0), 3600L));

        DailyStatsService.Result result = new DailyStatsService().aggregate(USER,
                SeedData.BIZ_DATE, pomodoros, List.of(), List.of(), List.of(),
                SeedData.SUBJECTS, SeedData.CHAPTER_KEYS);

        assertTrue(result.dailyStats().isEmpty());
        assertTrue(result.snapshot().rows().isEmpty());
    }
}
