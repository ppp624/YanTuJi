package com.yantuji.diagnose;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * D-09：指标快照。SRS §7.1 的 daily_stats 字段清单缺少按科目/章节维度，
 * 而附录 B 的四个指标依赖这些维度，故在此以「快照内的明细维度」承载，
 * 不改动既定的 15 张表清单。真实工程中由 UC-11 日结 Job 生成。
 */
public final class MetricSnapshot {

    /** 一次模考。BR-06：跨科目比较一律使用 rate = score / fullScore。 */
    public record ExamPoint(String subject, int score, int fullScore, LocalDate studyDate, int seq) {
        public ExamPoint {
            if (fullScore <= 0) {
                throw new IllegalArgumentException("满分必须为正数");
            }
        }

        public double rate() {
            return (double) score / fullScore;
        }
    }

    /** 某业务日、某科目的聚合行。chapterErrors 的键为 "科目|章节"。 */
    public record DailyRow(LocalDate studyDate, String subject, double hours,
                           int taskTotal, int taskDone, Map<String, Integer> chapterErrors) {
        public DailyRow {
            chapterErrors = Map.copyOf(chapterErrors);
        }
    }

    private final List<DailyRow> rows;
    private final List<ExamPoint> exams;

    public MetricSnapshot(List<DailyRow> rows, List<ExamPoint> exams) {
        this.rows = List.copyOf(rows);
        this.exams = List.copyOf(exams);
    }

    public List<DailyRow> rows() {
        return rows;
    }

    public List<ExamPoint> exams() {
        return exams;
    }
}
