package com.yantuji.diagnose;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AC-03 / TC-10 的最小种子数据：恰好让四条内置规则各命中一次，共 4 条结果。
 * 每个场景 = 一个科目 / 章节，互不串扰，便于 TC-13 验证 scope 无误报。
 *
 * <p>真实工程中等价于 SRS §10.3 的 90 天种子数据；本期按 plan.md §5.1 只构造最小场景集。
 */
public final class SeedData {

    public static final LocalDate BIZ_DATE = LocalDate.of(2026, 11, 18);
    public static final String MATH = "数学";
    public static final String ENGLISH = "英语";
    public static final String POLITICS = "政治";
    public static final String MATH_CHAPTER = MATH + "|高数第3章";

    public static final List<String> SUBJECTS = List.of(MATH, ENGLISH, POLITICS);
    public static final List<String> CHAPTER_KEYS = List.of(
            MATH_CHAPTER, MATH + "|线代第1章", POLITICS + "|马原第2章");

    private SeedData() {
    }

    public static MetricSnapshot.DailyRow row(LocalDate date, String subject, double hours,
                                              int taskTotal, int taskDone,
                                              Map<String, Integer> chapterErrors) {
        return new MetricSnapshot.DailyRow(date, subject, hours, taskTotal, taskDone, chapterErrors);
    }

    public static MetricSnapshot.ExamPoint exam(String subject, int score, int fullScore,
                                                LocalDate date, int seq) {
        return new MetricSnapshot.ExamPoint(subject, score, fullScore, date, seq);
    }

    /** 返回可变列表，供 TC-07 验证「原始指标被改动后证据快照不变」。 */
    public static List<MetricSnapshot.DailyRow> allHitRows() {
        List<MetricSnapshot.DailyRow> rows = new ArrayList<>();
        // ① 数学：完成率 2/10 = 0.20 < 0.40；7 天累计投入 8 小时；高数第3章 30 天内 8 道错题
        rows.add(row(BIZ_DATE, MATH, 5.0, 10, 2, Map.of(MATH_CHAPTER, 7)));
        rows.add(row(BIZ_DATE.minusDays(2), MATH, 3.0, 0, 0, Map.of(MATH_CHAPTER, 1)));
        // ② 政治：完成率 6/6 = 1.0（不误报）；2 天内 3 次模考，得分率 0.80 → 0.70 → 0.60
        rows.add(row(BIZ_DATE.minusDays(1), POLITICS, 1.0, 4, 4, Map.of()));
        rows.add(row(BIZ_DATE, POLITICS, 1.5, 2, 2, Map.of()));
        // ③ 英语：窗口内完全无记录 → 「科目连续无记录」规则命中，且不会误报完成率规则
        return rows;
    }

    public static List<MetricSnapshot.ExamPoint> allHitExams() {
        return List.of(
                exam(POLITICS, 80, 100, BIZ_DATE.minusDays(1), 1),   // 100 分制 → 0.80
                exam(POLITICS, 105, 150, BIZ_DATE.minusDays(1), 2),  // 150 分制 → 0.70
                exam(POLITICS, 60, 100, BIZ_DATE, 3)                 // 100 分制 → 0.60
        );
    }

    public static MetricSnapshot allHit() {
        return new MetricSnapshot(allHitRows(), allHitExams());
    }

    /** UC-12 E2：窗口内无任何数据。 */
    public static MetricSnapshot empty() {
        return new MetricSnapshot(List.of(), List.of());
    }

    public static MetricWindow window(MetricSnapshot snapshot) {
        return new MetricWindow(snapshot, BIZ_DATE, SUBJECTS, CHAPTER_KEYS);
    }

    public static MetricWindow window(MetricSnapshot snapshot,
                                      List<String> subjects, List<String> chapterKeys) {
        return new MetricWindow(snapshot, BIZ_DATE, subjects, chapterKeys);
    }
}
