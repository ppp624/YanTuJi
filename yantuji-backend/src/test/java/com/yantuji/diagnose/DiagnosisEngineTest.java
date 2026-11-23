package com.yantuji.diagnose;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NFR-M-03 参数化 / 表驱动测试：18 条用例，覆盖 plan.md §7 的 TC-01 ~ TC-18。
 * 所有断言真实执行，输出由 TestRunner 打印，test.md 直接引用该输出。
 */
public final class DiagnosisEngineTest {

    private static final String USER = "u-1001";

    public static void main(String[] args) {
        TestRunner runner = new TestRunner();
        new DiagnosisEngineTest().register(runner);
        printRealSample();
        runner.printSummary();
        System.exit(runner.exitCode());
    }

    /** 把四条内置规则在种子数据上的真实文案与 evidence_json 打进同一份可复现日志。 */
    private static void printRealSample() {
        ResultSink sink = new ResultSink.InMemory();
        DiagnosisEngine engine = new DiagnosisEngine(sink);
        List<DiagnosisResult> got = engine.evaluate(RuleSet.builtIn(),
                SeedData.window(SeedData.allHit()), SeedData.BIZ_DATE, USER);
        System.out.println("---- 四条内置规则的实际输出样例 (biz_date=" + SeedData.BIZ_DATE + ") ----");
        for (DiagnosisResult r : got) {
            System.out.println("[" + r.severity() + "] " + r.ruleCode() + " @" + r.scopeKey());
            System.out.println("  message : " + r.message());
            System.out.println("  evidence: " + r.evidence().toJsonLike());
        }
        System.out.println("run_report: " + engine.lastRunReport());
        System.out.println("------------------------------------------------------------");
    }

    private void register(TestRunner t) {
        t.run("TC-01", "指标恰好等于阈值的边界语义", this::tc01);
        t.run("TC-02", "窗口内无任何数据不误报", this::tc02);
        t.run("TC-03", "连续下滑中间夹一次上升", this::tc03);
        t.run("TC-04", "enabled=false 的规则被跳过", this::tc04);
        t.run("TC-05", "23:50 与次日 00:30 同一业务日", this::tc05);
        t.run("TC-06", "100/150 分制统一按得分率", this::tc06);
        t.run("TC-07", "原始指标改动后证据快照不变", this::tc07);
        t.run("TC-08", "同一业务日重复执行幂等", this::tc08);
        t.run("TC-09", "priority 升序且同键不重复", this::tc09);
        t.run("TC-10", "种子数据四条内置规则全命中", this::tc10);
        t.run("TC-11", "运行时插入第 5 条规则即生效", this::tc11);
        t.run("TC-12", "章节错题 6 / 5 的 GTE 边界", this::tc12);
        t.run("TC-13", "scope=SUBJECT 多科目无误报", this::tc13);
        t.run("TC-14", "模板占位符全部渲染为实值", this::tc14);
        t.run("TC-15", "30 天窗口排除第 31 天数据", this::tc15);
        t.run("TC-16", "severity 映射 WARN/INFO/ERROR", this::tc16);
        t.run("TC-17", "时长极高不构成隐藏条件", this::tc17);
        t.run("TC-18", "单规则异常隔离且其余照常", this::tc18);
    }

    public void runCase(String id, TestRunner.Assert a) {
        switch (id) {
            case "TC-01" -> tc01(a);
            case "TC-02" -> tc02(a);
            case "TC-03" -> tc03(a);
            case "TC-04" -> tc04(a);
            case "TC-05" -> tc05(a);
            case "TC-06" -> tc06(a);
            case "TC-07" -> tc07(a);
            case "TC-08" -> tc08(a);
            case "TC-09" -> tc09(a);
            case "TC-10" -> tc10(a);
            case "TC-11" -> tc11(a);
            case "TC-12" -> tc12(a);
            case "TC-13" -> tc13(a);
            case "TC-14" -> tc14(a);
            case "TC-15" -> tc15(a);
            case "TC-16" -> tc16(a);
            case "TC-17" -> tc17(a);
            case "TC-18" -> tc18(a);
            default -> throw new IllegalArgumentException("未知用例: " + id);
        }
    }

    // ---------------------------------------------------------------- 用例

    private void tc01(TestRunner.Assert a) {
        a.isFalse("LT 0.40 等于时不命中", Operator.LT.matches(0.40d, 0.40d));
        a.isTrue("GTE 7 等于时命中", Operator.GTE.matches(7d, 7d));
        a.isFalse("LT 0.41 不命中", Operator.LT.matches(0.41d, 0.40d));
        a.isTrue("GTE 8 命中", Operator.GTE.matches(8d, 7d));

        List<MetricSnapshot.DailyRow> rows = List.of(
                SeedData.row(SeedData.BIZ_DATE, SeedData.MATH, 4.0, 10, 4, Map.of()));
        List<DiagnosisResult> got = evaluate(
                List.of(rule("HIGH_HOURS_LOW_DONE")),
                SeedData.window(new MetricSnapshot(rows, List.of()),
                        List.of(SeedData.MATH), List.of()));
        a.eq("完成率恰好 0.40 时结果数", 0, got.size());
    }

    private void tc02(TestRunner.Assert a) {
        ResultSink sink = new ResultSink.InMemory();
        DiagnosisEngine engine = new DiagnosisEngine(sink);
        List<DiagnosisResult> got = engine.evaluate(RuleSet.builtIn(),
                SeedData.window(SeedData.empty()), SeedData.BIZ_DATE, USER);
        a.eq("空窗口结果数", 0, got.size());
        a.eq("空窗口仓储数", 0, sink.findAll().size());
        a.eq("空窗口无异常", 0, engine.lastRunReport().errors().size());
        a.isTrue("NO_VALUE 被跳过而非当成 0",
                engine.lastRunReport().skippedNoValue() > 0);
    }

    private void tc03(TestRunner.Assert a) {
        LocalDate d1 = SeedData.BIZ_DATE.minusDays(1);
        List<MetricSnapshot.ExamPoint> exams = List.of(
                SeedData.exam(SeedData.POLITICS, 80, 100, d1, 1),    // 0.80
                SeedData.exam(SeedData.POLITICS, 135, 150, d1, 2),   // 0.90（中间上升）
                SeedData.exam(SeedData.POLITICS, 70, 100, SeedData.BIZ_DATE, 3)); // 0.70
        ResultSink sink = new ResultSink.InMemory();
        DiagnosisEngine engine = new DiagnosisEngine(sink);
        List<DiagnosisResult> got = engine.evaluate(
                List.of(rule("EXAM_RATE_DROP")),
                SeedData.window(new MetricSnapshot(List.of(), exams),
                        List.of(SeedData.POLITICS), List.of()),
                SeedData.BIZ_DATE, USER);
        a.eq("夹一次上升不命中", 0, got.size());
        a.isTrue("连续性不成立返回 NO_VALUE",
                engine.lastRunReport().skippedNoValue() > 0);
    }

    private void tc04(TestRunner.Assert a) {
        List<DiagnosisRule> rules = RuleSet.builtIn().stream()
                .map(r -> r.ruleCode().equals("HIGH_HOURS_LOW_DONE")
                        ? r.withEnabled(false) : r)
                .toList();
        ResultSink sink = new ResultSink.InMemory();
        DiagnosisEngine engine = new DiagnosisEngine(sink);
        List<DiagnosisResult> got = engine.evaluate(rules,
                SeedData.window(SeedData.allHit()), SeedData.BIZ_DATE, USER);
        a.isFalse("停用规则不产出", codes(got).contains("HIGH_HOURS_LOW_DONE"));
        a.eq("其余三条照常", 3, got.size());
        a.eq("参与求值的规则数", 3, engine.lastRunReport().rulesEvaluated());
    }

    private void tc05(TestRunner.Assert a) {
        LocalDate day = LocalDate.of(2026, 11, 18);
        a.eq("23:50 归当日", day, BusinessDate.of(LocalDateTime.of(2026, 11, 18, 23, 50), 4));
        a.eq("次日 00:30 归前一日", day,
                BusinessDate.of(LocalDateTime.of(2026, 11, 19, 0, 30), 4));
        a.eq("04:00 整归当日", day, BusinessDate.of(LocalDateTime.of(2026, 11, 18, 4, 0), 4));
        a.eq("03:59 归前一日", day.minusDays(1),
                BusinessDate.of(LocalDateTime.of(2026, 11, 18, 3, 59), 4));
    }

    private void tc06(TestRunner.Assert a) {
        a.eqDouble("100 分制 80/100", 0.80,
                SeedData.exam(SeedData.POLITICS, 80, 100, SeedData.BIZ_DATE, 1).rate());
        a.eqDouble("150 分制 120/150", 0.80,
                SeedData.exam(SeedData.POLITICS, 120, 150, SeedData.BIZ_DATE, 1).rate());
        MetricWindow w = SeedData.window(SeedData.allHit()).withDays(2);
        MetricWindow.Unit unit = new MetricWindow.Unit(
                Scope.SUBJECT, SeedData.POLITICS, SeedData.POLITICS, null);
        MetricResolver.ExamTrend trend = MetricResolver.Registry.examTrend(unit, w);
        a.isTrue("混合满分下构成连续下滑", trend.valid());
        a.eqDouble("delta 取两个下滑区间较小值", -0.10, trend.delta());
    }

    private void tc07(TestRunner.Assert a) {
        List<MetricSnapshot.DailyRow> rows = SeedData.allHitRows();  // 可变原始列表
        MetricSnapshot snapshot = new MetricSnapshot(rows, SeedData.allHitExams());
        DiagnosisResult hit = evaluate(
                List.of(rule("HIGH_HOURS_LOW_DONE")),
                SeedData.window(snapshot)).get(0);
        String before = hit.evidence().toJsonLike();
        Double rate = hit.evidence().metricValues().get("subject_completion_rate");
        a.eqDouble("证据固化命中时刻完成率", 0.20, rate);
        a.eq("证据固化阈值", 0.40, hit.evidence().thresholds().get("subject_completion_rate"));

        rows.clear();   // 修改原始指标
        a.eq("原始指标清空后证据字符串不变", before, hit.evidence().toJsonLike());
        a.eqDouble("原始指标清空后证据数值不变", 0.20,
                hit.evidence().metricValues().get("subject_completion_rate"));
        try {
            hit.evidence().metricValues().put("injected", 1.0d);
            a.fail("EvidenceSnapshot 的 metricValues 应为不可变副本");
        } catch (UnsupportedOperationException expected) {
            a.isTrue("证据 Map 不可变", true);
        }
    }

    private void tc08(TestRunner.Assert a) {
        ResultSink sink = new ResultSink.InMemory();
        DiagnosisEngine engine = new DiagnosisEngine(sink);
        List<DiagnosisResult> first = evaluate(RuleSet.builtIn(),
                SeedData.window(SeedData.allHit()), engine);
        List<DiagnosisResult> second = evaluate(RuleSet.builtIn(),
                SeedData.window(SeedData.allHit()), engine);
        a.eq("首次新增 4 条", 4, first.size());
        a.eq("重复执行新增 0 条", 0, second.size());
        a.eq("仓储总数仍为 4", 4, sink.findAll().size());
        a.eq("幂等键重复计数", 4, engine.lastRunReport().duplicated());
    }

    private void tc09(TestRunner.Assert a) {
        List<DiagnosisRule> three = RuleSet.builtIn().stream()
                .filter(r -> !r.ruleCode().equals("EXAM_RATE_DROP"))
                .toList();
        List<DiagnosisResult> got = evaluate(three, SeedData.window(SeedData.allHit()));
        a.eq("三条规则命中数", 3, got.size());
        a.eq("按 priority 升序", List.of(
                        "HIGH_HOURS_LOW_DONE", "SUBJECT_SILENT", "CHAPTER_ERROR_PILE"),
                got.stream().map(DiagnosisResult::ruleCode).toList());
        a.eq("幂等键互不重复", 3L,
                got.stream().map(DiagnosisResult::idempotencyKey).distinct().count());
    }

    private void tc10(TestRunner.Assert a) {
        List<DiagnosisResult> got = evaluate(RuleSet.builtIn(), SeedData.window(SeedData.allHit()));
        a.eq("四条内置规则全部命中", 4, got.size());
        a.eq("命中集合", Set.of("HIGH_HOURS_LOW_DONE", "SUBJECT_SILENT",
                        "CHAPTER_ERROR_PILE", "EXAM_RATE_DROP"), codes(got));
        a.isTrue("每条结果都带证据", got.stream().allMatch(r -> r.evidence() != null));
        a.isTrue("每条结果都有非空文案", got.stream().noneMatch(r -> r.message().isBlank()));
    }

    private void tc11(TestRunner.Assert a) {
        DiagnosisRule extra = new DiagnosisRule(
                "VERY_LOW_COMPLETION",
                List.of(new DiagnosisRule.Condition("subject_completion_rate", Operator.LT, 0.30d)),
                7, Scope.SUBJECT, Severity.INFO,
                "{subject} 近 {window} 天完成率 {rate}，建议立即复盘",
                true, 5);
        List<DiagnosisRule> rules = RuleSet.with(RuleSet.builtIn(), extra);
        List<DiagnosisResult> got = evaluate(rules, SeedData.window(SeedData.allHit()));
        a.eq("插入第 5 条后共 5 条结果", 5, got.size());
        a.isTrue("新规则产出结果", codes(got).contains("VERY_LOW_COMPLETION"));
        a.isTrue("新规则按自己的模板渲染",
                first(got, "VERY_LOW_COMPLETION").message().contains("完成率 0.20"));
        a.eq("新规则自带 severity", Severity.INFO,
                first(got, "VERY_LOW_COMPLETION").severity());
    }

    private void tc12(TestRunner.Assert a) {
        a.eq("恰好 6 道错题命中", 1, chapterErrorsHit(6));
        a.eq("恰好 5 道错题不命中", 0, chapterErrorsHit(5));
    }

    private void tc13(TestRunner.Assert a) {
        List<DiagnosisResult> got = evaluate(
                List.of(rule("HIGH_HOURS_LOW_DONE")), SeedData.window(SeedData.allHit()));
        a.eq("仅一条命中", 1, got.size());
        a.eq("命中科目为数学", SeedData.MATH, got.get(0).scopeKey());
        a.isFalse("英语未误报",
                got.stream().anyMatch(r -> SeedData.ENGLISH.equals(r.scopeKey())));
        a.isFalse("政治未误报",
                got.stream().anyMatch(r -> SeedData.POLITICS.equals(r.scopeKey())));
    }

    private void tc14(TestRunner.Assert a) {
        List<DiagnosisResult> got = evaluate(RuleSet.builtIn(), SeedData.window(SeedData.allHit()));
        for (DiagnosisResult r : got) {
            a.isFalse(r.ruleCode() + " 无残留占位符", r.message().contains("{"));
            a.isFalse(r.ruleCode() + " 无 N/A 兜底值", r.message().contains("N/A"));
        }
        a.isTrue("{hours} 由窗口累计时长填充",
                first(got, "HIGH_HOURS_LOW_DONE").message().contains("8 小时"));
        a.isTrue("{window} 为 7",
                first(got, "HIGH_HOURS_LOW_DONE").message().contains("近 7 天"));
        a.isTrue("{rate} 为 0.20",
                first(got, "HIGH_HOURS_LOW_DONE").message().contains("仅 0.20"));
        a.isTrue("{days} 为 7",
                first(got, "SUBJECT_SILENT").message().contains("7 天"));
        a.isTrue("{count} 为 8",
                first(got, "CHAPTER_ERROR_PILE").message().contains("8 道错题"));
        a.isTrue("{rate1}/{rate2} 为 0.70 / 0.60",
                first(got, "EXAM_RATE_DROP").message().contains("0.70 → 0.60"));
    }

    private void tc15(TestRunner.Assert a) {
        List<MetricSnapshot.DailyRow> rows = List.of(
                SeedData.row(SeedData.BIZ_DATE.minusDays(30), SeedData.MATH, 1.0, 1, 1,
                        Map.of(SeedData.MATH_CHAPTER, 100)),
                SeedData.row(SeedData.BIZ_DATE, SeedData.MATH, 1.0, 1, 1,
                        Map.of(SeedData.MATH_CHAPTER, 6)));
        MetricWindow w = SeedData.window(new MetricSnapshot(rows, List.of()),
                SeedData.SUBJECTS, List.of(SeedData.MATH_CHAPTER)).withDays(30);
        MetricWindow.Unit unit = new MetricWindow.Unit(
                Scope.CHAPTER, SeedData.MATH_CHAPTER, SeedData.MATH, "高数第3章");
        MetricValue value = MetricResolver.Registry.builtIn()
                .get("chapter_error_count").resolve(unit, w);
        a.eq("30 天窗口起始日", SeedData.BIZ_DATE.minusDays(29), w.windowStart());
        a.eqDouble("第 31 天的 100 道错题未计入", 6.0, value.value());
    }

    private void tc16(TestRunner.Assert a) {
        List<DiagnosisResult> got = evaluate(RuleSet.builtIn(), SeedData.window(SeedData.allHit()));
        a.eq("warn → WARN", Severity.WARN,
                first(got, "HIGH_HOURS_LOW_DONE").severity());
        a.eq("info → INFO", Severity.INFO,
                first(got, "SUBJECT_SILENT").severity());
        a.eq("warn → WARN", Severity.WARN,
                first(got, "CHAPTER_ERROR_PILE").severity());
        a.eq("error → ERROR", Severity.ERROR,
                first(got, "EXAM_RATE_DROP").severity());
    }

    private void tc17(TestRunner.Assert a) {
        List<MetricSnapshot.DailyRow> highHoursOkRate = List.of(
                SeedData.row(SeedData.BIZ_DATE, SeedData.MATH, 100.0, 10, 9, Map.of()));
        List<DiagnosisResult> notHit = evaluate(
                List.of(rule("HIGH_HOURS_LOW_DONE")),
                SeedData.window(new MetricSnapshot(highHoursOkRate, List.of()),
                        List.of(SeedData.MATH), List.of()));
        a.eq("时长极高但完成率达标时不命中", 0, notHit.size());

        List<MetricSnapshot.DailyRow> highHoursLowRate = List.of(
                SeedData.row(SeedData.BIZ_DATE, SeedData.MATH, 12.0, 10, 2, Map.of()));
        List<DiagnosisResult> hit = evaluate(
                List.of(rule("HIGH_HOURS_LOW_DONE")),
                SeedData.window(new MetricSnapshot(highHoursLowRate, List.of()),
                        List.of(SeedData.MATH), List.of()));
        a.eq("完成率不达标时命中", 1, hit.size());
        a.isTrue("{hours} = 12", hit.get(0).message().contains("12 小时"));
        a.eqDouble("证据只固化唯一条件的完成率", 0.20,
                hit.get(0).evidence().metricValues().get("subject_completion_rate"));
        a.eq("证据中条件指标只有一项", 1,
                hit.get(0).evidence().metricValues().size());
    }

    private void tc18(TestRunner.Assert a) {
        Map<String, MetricResolver> broken = MetricResolver.Registry.copyOfBuiltIn();
        broken.put("subject_completion_rate", (unit, window) -> {
            throw new IllegalStateException("模拟数据源异常");
        });
        DiagnosisRule bad = new DiagnosisRule(
                "BROKEN_RESOLVER",
                List.of(new DiagnosisRule.Condition("subject_completion_rate", Operator.LT, 0.40d)),
                7, Scope.GLOBAL, Severity.WARN, "{subject} 异常测试 {window}", true, 1);
        DiagnosisRule good = new DiagnosisRule(
                "HEALTHY_RESOLVER",
                List.of(new DiagnosisRule.Condition("chapter_error_count", Operator.GTE, 0d)),
                7, Scope.GLOBAL, Severity.INFO, "{subject} 正常测试 {window}", true, 2);

        ResultSink sink = new ResultSink.InMemory();
        DiagnosisEngine engine = new DiagnosisEngine(sink, broken);
        List<DiagnosisResult> got = engine.evaluate(List.of(bad, good),
                SeedData.window(SeedData.allHit()), SeedData.BIZ_DATE, USER);
        a.eq("异常被隔离，errors 记录 1 条", 1, engine.lastRunReport().errors().size());
        a.isTrue("错误文本含异常规则标识",
                engine.lastRunReport().errors().get(0).contains("BROKEN_RESOLVER"));
        a.eq("其余规则照常产出", 1, got.size());
        a.eq("产出的是正常规则", "HEALTHY_RESOLVER", got.get(0).ruleCode());
    }

    // ---------------------------------------------------------------- 辅助

    private static DiagnosisRule rule(String ruleCode) {
        return RuleSet.builtIn().stream()
                .filter(r -> r.ruleCode().equals(ruleCode))
                .findFirst().orElseThrow();
    }

    private static Set<String> codes(List<DiagnosisResult> results) {
        return new LinkedHashSet<>(results.stream()
                .map(DiagnosisResult::ruleCode).toList());
    }

    private static DiagnosisResult first(List<DiagnosisResult> results, String ruleCode) {
        return results.stream().filter(r -> r.ruleCode().equals(ruleCode))
                .findFirst().orElseThrow(() -> new AssertionError("未命中规则: " + ruleCode));
    }

    private static List<DiagnosisResult> evaluate(List<DiagnosisRule> rules, MetricWindow window) {
        ResultSink sink = new ResultSink.InMemory();
        return evaluate(rules, window, new DiagnosisEngine(sink));
    }

    private static List<DiagnosisResult> evaluate(List<DiagnosisRule> rules, MetricWindow window,
                                                  DiagnosisEngine engine) {
        return engine.evaluate(rules, window, SeedData.BIZ_DATE, USER);
    }

    private static int chapterErrorsHit(int count) {
        List<MetricSnapshot.DailyRow> rows = List.of(
                SeedData.row(SeedData.BIZ_DATE, SeedData.MATH, 1.0, 1, 1,
                        Map.of(SeedData.MATH_CHAPTER, count)));
        return evaluate(List.of(rule("CHAPTER_ERROR_PILE")),
                SeedData.window(new MetricSnapshot(rows, List.of()),
                        List.of(SeedData.MATH), List.of(SeedData.MATH_CHAPTER))).size();
    }
}
