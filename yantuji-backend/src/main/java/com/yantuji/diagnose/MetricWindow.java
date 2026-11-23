package com.yantuji.diagnose;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * UC-12 主流程第 3-4 步：按 window_days 截取业务日窗口，并按 scope 展开求值单元。
 * subjects 与 chapterKeys 是「报考科目 / 已录入章节」的全集，不从窗口内有数据的行反推，
 * 这样近 N 天完全无记录的科目仍会被展开，「科目连续无记录」类规则才能命中（UC-12 E2）。
 */
public final class MetricWindow {

    /** 一个求值单元：一条规则在某个维度上的一次判定。 */
    public record Unit(Scope scope, String key, String subject, String chapter) {
    }

    private final MetricSnapshot snapshot;
    private final LocalDate bizDate;
    private final int days;
    private final List<String> subjects;
    private final List<String> chapterKeys;

    public MetricWindow(MetricSnapshot snapshot, LocalDate bizDate,
                        List<String> subjects, List<String> chapterKeys) {
        this(snapshot, bizDate, 30, subjects, chapterKeys);
    }

    private MetricWindow(MetricSnapshot snapshot, LocalDate bizDate, int days,
                         List<String> subjects, List<String> chapterKeys) {
        if (days < 1) {
            throw new IllegalArgumentException("window_days 必须 >= 1");
        }
        this.snapshot = Objects.requireNonNull(snapshot);
        this.bizDate = Objects.requireNonNull(bizDate);
        this.days = days;
        this.subjects = List.copyOf(subjects);
        this.chapterKeys = List.copyOf(chapterKeys);
    }

    public MetricWindow withDays(int windowDays) {
        return new MetricWindow(snapshot, bizDate, windowDays, subjects, chapterKeys);
    }

    public int days() {
        return days;
    }

    public LocalDate bizDate() {
        return bizDate;
    }

    /** window_days = N 覆盖含当日在内的 N 个业务日，故起始日为 bizDate - (N-1)。 */
    public LocalDate windowStart() {
        return bizDate.minusDays(days - 1L);
    }

    public List<MetricSnapshot.DailyRow> rowsInWindow() {
        return snapshot.rows().stream()
                .filter(r -> !r.studyDate().isBefore(windowStart()) && !r.studyDate().isAfter(bizDate))
                .toList();
    }

    public List<MetricSnapshot.ExamPoint> examsInWindow() {
        return snapshot.exams().stream()
                .filter(e -> !e.studyDate().isBefore(windowStart()) && !e.studyDate().isAfter(bizDate))
                .toList();
    }

    public List<Unit> expand(Scope scope) {
        List<Unit> units = new ArrayList<>();
        switch (scope) {
            case SUBJECT -> subjects.forEach(s -> units.add(new Unit(scope, s, s, null)));
            case CHAPTER -> chapterKeys.forEach(k -> {
                String[] parts = k.split("\\|", 2);
                String subject = parts[0];
                String chapter = parts.length > 1 ? parts[1] : "";
                units.add(new Unit(scope, k, subject, chapter));
            });
            case GLOBAL -> units.add(new Unit(scope, "GLOBAL", null, null));
        }
        return units;
    }
}
