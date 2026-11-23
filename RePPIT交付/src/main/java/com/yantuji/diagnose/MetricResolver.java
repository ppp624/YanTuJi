package com.yantuji.diagnose;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 方案 B 核心：按 metric 名注册的指标解析策略。求值器只认 metric，不认 rule_code。
 * 新增一个全新指标 = 注册一个策略；新增一条规则 = 插一行数据（NFR-M-04）。
 */
public interface MetricResolver {

    MetricValue resolve(MetricWindow.Unit unit, MetricWindow window);

    /** metric 名 → message_template 占位符名。常量映射，不含任何 rule_code。 */
    Map<String, String> PLACEHOLDERS = Map.of(
            "subject_completion_rate", "rate",
            "days_since_last_study", "days",
            "chapter_error_count", "count",
            "subject_hours", "hours",
            "exam_rate_prev", "rate1",
            "exam_rate_last", "rate2"
    );

    /** 连续两次模考下滑的分析结果（D-04）。 */
    record ExamTrend(boolean valid, double delta, double rate1, double rate2) {
        static ExamTrend invalid() {
            return new ExamTrend(false, 0d, 0d, 0d);
        }
    }

    final class Registry {

        private Registry() {
        }

        public static Map<String, MetricResolver> copyOfBuiltIn() {
            return new LinkedHashMap<>(builtIn());
        }

        public static Map<String, MetricResolver> builtIn() {
            Map<String, MetricResolver> m = new LinkedHashMap<>();

            m.put("subject_completion_rate", (unit, w) -> {
                int total = 0;
                int done = 0;
                for (MetricSnapshot.DailyRow row : w.rowsInWindow()) {
                    if (Objects.equals(row.subject(), unit.subject())) {
                        total += row.taskTotal();
                        done += row.taskDone();
                    }
                }
                return total == 0 ? MetricValue.noValue() : MetricValue.present((double) done / total);
            });

            m.put("days_since_last_study", (unit, w) -> {
                List<MetricSnapshot.DailyRow> all = w.rowsInWindow();
                if (all.isEmpty()) {
                    return MetricValue.noValue();
                }
                LocalDate last = null;
                for (MetricSnapshot.DailyRow row : all) {
                    if (Objects.equals(row.subject(), unit.subject())
                            && (row.hours() > 0 || row.taskTotal() > 0)) {
                        if (last == null || row.studyDate().isAfter(last)) {
                            last = row.studyDate();
                        }
                    }
                }
                // 窗口内完全无该科目记录：返回窗口长度，表示「至少 windowDays 天没有记录」
                return last == null
                        ? MetricValue.present(w.days())
                        : MetricValue.present(ChronoUnit.DAYS.between(last, w.bizDate()));
            });

            m.put("chapter_error_count", (unit, w) -> {
                List<MetricSnapshot.DailyRow> all = w.rowsInWindow();
                if (all.isEmpty()) {
                    return MetricValue.noValue();
                }
                int sum = 0;
                for (MetricSnapshot.DailyRow row : all) {
                    sum += row.chapterErrors().getOrDefault(unit.key(), 0);
                }
                return MetricValue.present(sum);
            });

            m.put("exam_rate_delta", (unit, w) -> {
                ExamTrend t = examTrend(unit, w);
                return t.valid() ? MetricValue.present(t.delta()) : MetricValue.noValue();
            });

            // 以下三个为辅助指标，只用于填充 message_template 与 evidence_json，不作为求值条件
            m.put("subject_hours", (unit, w) -> {
                List<MetricSnapshot.DailyRow> all = w.rowsInWindow();
                if (all.isEmpty()) {
                    return MetricValue.noValue();
                }
                double hours = 0;
                boolean seen = false;
                for (MetricSnapshot.DailyRow row : all) {
                    if (Objects.equals(row.subject(), unit.subject())) {
                        hours += row.hours();
                        seen = true;
                    }
                }
                return seen ? MetricValue.present(hours) : MetricValue.noValue();
            });

            m.put("exam_rate_prev", (unit, w) -> {
                ExamTrend t = examTrend(unit, w);
                return t.valid() ? MetricValue.present(t.rate1()) : MetricValue.noValue();
            });

            m.put("exam_rate_last", (unit, w) -> {
                ExamTrend t = examTrend(unit, w);
                return t.valid() ? MetricValue.present(t.rate2()) : MetricValue.noValue();
            });

            return m;
        }

        /**
         * D-04：连续两次下滑需要 3 个得分率点，且相邻两个 delta 均为负。
         * 中间夹一次上升 → invalid → NO_VALUE → 不命中（设计决策 TC-03）。
         * 使用 rate 而非原始分数，兼容 100 / 150 分制（BR-06）。
         */
        public static ExamTrend examTrend(MetricWindow.Unit unit, MetricWindow w) {
            List<MetricSnapshot.ExamPoint> pts = w.examsInWindow().stream()
                    .filter(e -> Objects.equals(e.subject(), unit.subject()))
                    .sorted(Comparator.comparingInt(MetricSnapshot.ExamPoint::seq))
                    .toList();
            if (pts.size() < 3) {
                return ExamTrend.invalid();
            }
            int n = pts.size();
            double r0 = pts.get(n - 3).rate();
            double r1 = pts.get(n - 2).rate();
            double r2 = pts.get(n - 1).rate();
            double d1 = r1 - r0;
            double d2 = r2 - r1;
            if (d1 < 0 && d2 < 0) {
                return new ExamTrend(true, Math.min(d1, d2), r1, r2);
            }
            return ExamTrend.invalid();
        }
    }
}
