package com.yantuji.diagnose;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 方案 B 的通用求值器：UC-12 主流程第 2~6 步。
 *
 * <p>本类不感知任何具体规则：源码中不含 rule_code 字面量，也不含 metric 的语义判断。
 * 规则种类由 DiagnosisRule 的数据决定，指标算法由 MetricResolver 的注册表决定。
 * 新增一条规则 = 插入一行数据（NFR-M-04），本类无需改动。
 */
public final class DiagnosisEngine {

    /** 单轮执行报告，供可观测性与测试断言使用（plan.md §9）。 */
    public record RunReport(int rulesEvaluated,
                            int unitsExpanded,
                            int skippedNoValue,
                            int matched,
                            int saved,
                            int duplicated,
                            List<String> errors) {
        public RunReport {
            errors = List.copyOf(errors);
        }
    }

    private static final Pattern SLOT = Pattern.compile("\\{([A-Za-z0-9_]+)\\}");

    private final ResultSink sink;
    private final Map<String, MetricResolver> resolvers;
    private RunReport lastReport;

    public DiagnosisEngine(ResultSink sink) {
        this(sink, MetricResolver.Registry.builtIn());
    }

    /** D-14：允许注入策略注册表，用于 UC-12 E3「单规则异常隔离」的验证（TC-18）。 */
    public DiagnosisEngine(ResultSink sink, Map<String, MetricResolver> resolvers) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.resolvers = new LinkedHashMap<>(Objects.requireNonNull(resolvers, "resolvers"));
    }

    public RunReport lastRunReport() {
        return lastReport;
    }

    /**
     * 求值流水线。返回本轮真正新增的结果（幂等键已存在的不会返回）。
     * 每条规则使用自己的 windowDays 从同一个窗口派生子窗口，互不影响。
     */
    public List<DiagnosisResult> evaluate(Collection<DiagnosisRule> rules,
                                          MetricWindow window,
                                          LocalDate bizDate,
                                          String userId) {
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(window, "window");
        Objects.requireNonNull(bizDate, "bizDate");
        Objects.requireNonNull(userId, "userId");

        // 步骤 2：过滤停用规则，按 priority 升序 + ruleCode 稳定排序（FR-08-02）
        List<DiagnosisRule> ordered = rules.stream()
                .filter(DiagnosisRule::enabled)
                .sorted(Comparator.comparingInt(DiagnosisRule::priority)
                        .thenComparing(DiagnosisRule::ruleCode))
                .toList();

        List<DiagnosisResult> added = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int unitsExpanded = 0;
        int skipped = 0;
        int matched = 0;
        int saved = 0;
        int duplicated = 0;
        String generatedAt = LocalDateTime.now().withNano(0)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        for (DiagnosisRule rule : ordered) {
            MetricWindow scopedWindow = window.withDays(rule.windowDays());
            Set<String> slots = slots(rule.messageTemplate());

            // 步骤 3：按 scope 展开求值单元
            for (MetricWindow.Unit unit : scopedWindow.expand(rule.scope())) {
                unitsExpanded++;
                try {
                    Map<String, String> vars = baseVars(rule, unit);
                    Map<String, Double> metricValues = new LinkedHashMap<>();
                    Map<String, Double> thresholds = new LinkedHashMap<>();

                    // 步骤 4：逐条件取指标、比较；NO_VALUE 与多条件 AND
                    boolean noValue = false;
                    boolean hit = true;
                    for (DiagnosisRule.Condition condition : rule.conditions()) {
                        MetricResolver resolver = resolvers.get(condition.metric());
                        if (resolver == null) {
                            throw new IllegalStateException("未注册的指标: " + condition.metric());
                        }
                        MetricValue value = resolver.resolve(unit, scopedWindow);
                        if (!value.isPresent()) {
                            noValue = true;
                            break;
                        }
                        metricValues.put(condition.metric(), value.value());
                        thresholds.put(condition.metric(), condition.threshold());
                        String slot = MetricResolver.PLACEHOLDERS.get(condition.metric());
                        if (slot != null) {
                            vars.putIfAbsent(slot, TemplateRenderer.number(value.value()));
                        }
                        if (!condition.operator().matches(value.value(), condition.threshold())) {
                            hit = false;
                            break;
                        }
                    }

                    if (noValue) {
                        skipped++;          // UC-12 E2：不抛异常、不写空结果
                        continue;
                    }
                    if (!hit) {
                        continue;
                    }

                    // 辅助指标：只用于填充模板占位符与证据，不参与条件判定（D-05）
                    for (Map.Entry<String, String> entry : MetricResolver.PLACEHOLDERS.entrySet()) {
                        String metric = entry.getKey();
                        String slot = entry.getValue();
                        if (!slots.contains(slot) || vars.containsKey(slot)) {
                            continue;
                        }
                        MetricResolver resolver = resolvers.get(metric);
                        if (resolver == null) {
                            throw new IllegalStateException("模板变量 {" + slot + "} 无对应指标策略");
                        }
                        MetricValue value = resolver.resolve(unit, scopedWindow);
                        if (!value.isPresent()) {
                            throw new IllegalStateException(
                                    "模板变量 {" + slot + "} 对应指标 " + metric + " 在窗口内无值");
                        }
                        vars.put(slot, TemplateRenderer.number(value.value()));
                    }

                    // 步骤 5：渲染文案 + 固化证据（BR-07）
                    String message = TemplateRenderer.render(rule.messageTemplate(), vars);
                    EvidenceSnapshot evidence = new EvidenceSnapshot(
                            rule.ruleCode(), metricValues, thresholds, rule.windowDays(),
                            rule.scope(), unit.key(), generatedAt, vars);
                    matched++;

                    // 步骤 6：幂等落库（FR-08-03 / BR-05）
                    DiagnosisResult result = new DiagnosisResult(
                            userId, rule.ruleCode(), bizDate, unit.key(),
                            rule.severity(), message, evidence);
                    if (sink.trySave(result)) {
                        saved++;
                        added.add(result);
                    } else {
                        duplicated++;
                    }
                } catch (RuntimeException ex) {
                    // 步骤 5 / UC-12 E3：单条规则异常隔离，不影响其余规则
                    errors.add(rule.ruleCode() + "@" + unit.key() + ": "
                            + ex.getClass().getSimpleName() + ": " + ex.getMessage());
                }
            }
        }

        lastReport = new RunReport(ordered.size(), unitsExpanded, skipped,
                matched, saved, duplicated, errors);
        return List.copyOf(added);
    }

    /** 与规则种类无关的维度变量；其余占位符一律由指标策略填充。 */
    private static Map<String, String> baseVars(DiagnosisRule rule, MetricWindow.Unit unit) {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("subject", unit.subject() == null ? "全部科目" : unit.subject());
        vars.put("chapter", unit.chapter() == null ? "" : unit.chapter());
        vars.put("window", String.valueOf(rule.windowDays()));
        vars.put("scope", rule.scope().name());
        vars.put("scope_key", unit.key());
        return vars;
    }

    private static Set<String> slots(String template) {
        Matcher matcher = SLOT.matcher(template);
        Set<String> result = new LinkedHashSet<>();
        while (matcher.find()) {
            result.add(matcher.group(1));
        }
        return result;
    }
}
