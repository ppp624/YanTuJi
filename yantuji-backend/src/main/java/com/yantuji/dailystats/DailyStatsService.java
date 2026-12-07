package com.yantuji.dailystats;

import com.yantuji.diagnose.BusinessDate;
import com.yantuji.diagnose.MetricSnapshot;
import com.yantuji.diagnose.MetricWindow;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * UC-11 日结：把业务明细按 BR-01 业务日汇总成 daily_stats，
 * 同时产出诊断所需的带维度 MetricSnapshot（D-09）。
 */
public final class DailyStatsService {

    public record Result(List<DailyStat> dailyStats, MetricSnapshot snapshot, MetricWindow window) {
    }

    public Result aggregate(String userId,
                            LocalDate bizDate,
                            Collection<Pomodoro> pomodoros,
                            Collection<Todo> todos,
                            Collection<ErrorEntry> errors,
                            Collection<Exam> exams,
                            Collection<String> subjects,
                            Collection<String> chapterKeys) {
        return aggregate(userId, bizDate, pomodoros, todos, errors, exams,
                subjects, chapterKeys, BusinessDate.DEFAULT_CUTOVER_HOUR);
    }

    public Result aggregate(String userId,
                            LocalDate bizDate,
                            Collection<Pomodoro> pomodoros,
                            Collection<Todo> todos,
                            Collection<ErrorEntry> errors,
                            Collection<Exam> exams,
                            Collection<String> subjects,
                            Collection<String> chapterKeys,
                            int cutoverHour) {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(bizDate, "bizDate");
        Objects.requireNonNull(subjects, "subjects");
        Objects.requireNonNull(chapterKeys, "chapterKeys");

        Map<LocalDate, Map<String, Double>> hours = new TreeMap<>();
        Map<LocalDate, Map<String, int[]>> tasks = new TreeMap<>();
        Map<LocalDate, Map<String, Integer>> errorsByChapter = new TreeMap<>();
        Map<LocalDate, List<MetricSnapshot.ExamPoint>> examsByDate = new TreeMap<>();

        for (Pomodoro p : pomodoros) {
            if (!Objects.equals(userId, p.userId())) {
                continue;
            }
            LocalDate date = BusinessDate.of(p.startedAt(), cutoverHour);
            hours.computeIfAbsent(date, k -> new HashMap<>())
                    .merge(p.subject(), p.actualSeconds() / 3600.0d, Double::sum);
        }

        for (Todo t : todos) {
            if (!Objects.equals(userId, t.userId())) {
                continue;
            }
            int[] counter = tasks.computeIfAbsent(t.studyDate(), k -> new HashMap<>())
                    .computeIfAbsent(t.subject(), k -> new int[2]);
            counter[0]++;
            if (t.done()) {
                counter[1]++;
            }
        }

        for (ErrorEntry e : errors) {
            if (!Objects.equals(userId, e.userId())) {
                continue;
            }
            LocalDate date = BusinessDate.of(e.createdAt(), cutoverHour);
            String key = e.subject() + "|" + e.chapter();
            errorsByChapter.computeIfAbsent(date, k -> new HashMap<>())
                    .merge(key, 1, Integer::sum);
        }

        for (Exam e : exams) {
            if (!Objects.equals(userId, e.userId())) {
                continue;
            }
            LocalDate date = BusinessDate.of(e.takenAt(), cutoverHour);
            examsByDate.computeIfAbsent(date, k -> new ArrayList<>())
                    .add(new MetricSnapshot.ExamPoint(
                            e.subject(), e.score(), e.fullScore(), date, e.seq()));
        }

        Set<LocalDate> dates = new TreeSet<>();
        dates.addAll(hours.keySet());
        dates.addAll(tasks.keySet());
        dates.addAll(errorsByChapter.keySet());
        dates.addAll(examsByDate.keySet());

        List<DailyStat> dailyStats = new ArrayList<>();
        List<MetricSnapshot.DailyRow> rows = new ArrayList<>();
        List<MetricSnapshot.ExamPoint> allExams = new ArrayList<>();

        for (LocalDate date : dates) {
            Map<String, Double> dayHours = hours.getOrDefault(date, Map.of());
            Map<String, int[]> dayTasks = tasks.getOrDefault(date, Map.of());
            Map<String, Integer> dayErrors = errorsByChapter.getOrDefault(date, Map.of());

            long totalSeconds = 0L;
            int taskTotal = 0;
            int taskDone = 0;
            int errorNew = 0;

            for (String subject : subjects) {
                double subjectHours = dayHours.getOrDefault(subject, 0d);
                int[] counter = dayTasks.getOrDefault(subject, new int[]{0, 0});
                Map<String, Integer> chapterErrors = new HashMap<>();
                String prefix = subject + "|";
                for (Map.Entry<String, Integer> entry : dayErrors.entrySet()) {
                    if (entry.getKey().startsWith(prefix)) {
                        chapterErrors.put(entry.getKey(), entry.getValue());
                    }
                }
                rows.add(new MetricSnapshot.DailyRow(
                        date, subject, subjectHours, counter[0], counter[1], chapterErrors));

                totalSeconds += Math.round(subjectHours * 3600.0d);
                taskTotal += counter[0];
                taskDone += counter[1];
                for (Integer count : chapterErrors.values()) {
                    errorNew += count;
                }
            }

            List<MetricSnapshot.ExamPoint> dayExams = examsByDate.getOrDefault(date, List.of());
            Double examRate = null;
            if (!dayExams.isEmpty()) {
                MetricSnapshot.ExamPoint last = dayExams.stream()
                        .max(Comparator.comparingInt(MetricSnapshot.ExamPoint::seq))
                        .orElseThrow();
                examRate = last.rate();
                allExams.addAll(dayExams);
            }

            dailyStats.add(new DailyStat(
                    userId, date, totalSeconds, taskTotal, taskDone, errorNew, examRate));
        }

        MetricSnapshot snapshot = new MetricSnapshot(rows, allExams);
        MetricWindow window = new MetricWindow(
                snapshot, bizDate, List.copyOf(subjects), List.copyOf(chapterKeys));
        return new Result(List.copyOf(dailyStats), snapshot, window);
    }
}
