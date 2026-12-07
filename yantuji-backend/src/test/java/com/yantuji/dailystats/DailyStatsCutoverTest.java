package com.yantuji.dailystats;

import com.yantuji.diagnose.BusinessDate;
import com.yantuji.diagnose.SeedData;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 日结聚合新增 cutoverHour 入参后，番茄 / 错题 / 考试三类明细都必须跟着按用户日切归集。 */
class DailyStatsCutoverTest {

    private static final String USER = "u-cutover";
    private static final LocalDateTime EARLY_MORNING =
            SeedData.BIZ_DATE.plusDays(1).atTime(4, 30);

    private static DailyStatsService.Result aggregate(int cutover, List<Pomodoro> pomodoros,
                                                       List<ErrorEntry> errors,
                                                       List<Exam> exams) {
        return new DailyStatsService().aggregate(USER, SeedData.BIZ_DATE,
                pomodoros, List.of(), errors, exams,
                SeedData.SUBJECTS, SeedData.CHAPTER_KEYS, cutover);
    }

    @Test
    void customCutoverAttributesEarlyMorningSessionToPreviousBusinessDate() {
        List<Pomodoro> pomodoros = List.of(
                new Pomodoro(USER, SeedData.MATH, EARLY_MORNING, 3600L));

        DailyStat defaultDay = aggregate(BusinessDate.DEFAULT_CUTOVER_HOUR,
                pomodoros, List.of(), List.of()).dailyStats().get(0);
        DailyStat lateCutoverDay = aggregate(6, pomodoros, List.of(), List.of()).dailyStats().get(0);

        assertEquals(SeedData.BIZ_DATE.plusDays(1), defaultDay.studyDate());
        assertEquals(SeedData.BIZ_DATE, lateCutoverDay.studyDate());
        assertEquals(3600L, lateCutoverDay.totalSeconds());
    }

    @Test
    void legacyEightArgOverloadStillUsesDefaultCutover() {
        List<Pomodoro> pomodoros = List.of(
                new Pomodoro(USER, SeedData.MATH, EARLY_MORNING, 1800L));

        DailyStatsService.Result legacy = new DailyStatsService().aggregate(USER,
                SeedData.BIZ_DATE, pomodoros, List.of(), List.of(), List.of(),
                SeedData.SUBJECTS, SeedData.CHAPTER_KEYS);
        DailyStatsService.Result explicit = aggregate(BusinessDate.DEFAULT_CUTOVER_HOUR,
                pomodoros, List.of(), List.of());

        assertEquals(explicit.dailyStats(), legacy.dailyStats());
    }

    @Test
    void errorsAndExamsAlsoHonorCustomCutover() {
        List<ErrorEntry> errors = List.of(new ErrorEntry(USER, SeedData.MATH,
                "高数第3章", EARLY_MORNING));
        List<Exam> exams = List.of(new Exam(USER, SeedData.MATH,
                80, 100, EARLY_MORNING, 1));

        DailyStat defaultDay = aggregate(BusinessDate.DEFAULT_CUTOVER_HOUR,
                List.of(), errors, exams).dailyStats().get(0);
        DailyStat lateCutoverDay = aggregate(6, List.of(), errors, exams).dailyStats().get(0);

        assertEquals(SeedData.BIZ_DATE.plusDays(1), defaultDay.studyDate());
        assertEquals(SeedData.BIZ_DATE, lateCutoverDay.studyDate());
        assertEquals(1, lateCutoverDay.errorNew());
        assertEquals(0.80d, lateCutoverDay.examRate(), 1e-9);
    }
}
