package com.yantuji.diagnose;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * FR-08-08 内置规则集：rule_code / metric / operator / threshold / window_days /
 * scope / severity / message_template 逐字采用 SRS V1.1 附录 B（见 plan.md D-02）。
 * enabled 与 priority 附录 B 未给数值，由 D-12 补充为 true 与 10/20/30/40。
 */
public final class RuleSet {

    private RuleSet() {
    }

    public static List<DiagnosisRule> builtIn() {
        return List.of(
                new DiagnosisRule(
                        "HIGH_HOURS_LOW_DONE",
                        List.of(new DiagnosisRule.Condition("subject_completion_rate", Operator.LT, 0.40d)),
                        7, Scope.SUBJECT, Severity.WARN,
                        "{subject} 近 {window} 天投入 {hours} 小时，但任务完成率仅 {rate}，建议拆分任务、降低单日任务量",
                        true, 10),
                new DiagnosisRule(
                        "SUBJECT_SILENT",
                        List.of(new DiagnosisRule.Condition("days_since_last_study", Operator.GTE, 7d)),
                        7, Scope.SUBJECT, Severity.INFO,
                        "{subject} 已连续 {days} 天没有学习记录，建议安排一次短时复习保持手感",
                        true, 20),
                new DiagnosisRule(
                        "CHAPTER_ERROR_PILE",
                        List.of(new DiagnosisRule.Condition("chapter_error_count", Operator.GTE, 6d)),
                        30, Scope.CHAPTER, Severity.WARN,
                        "{subject} · {chapter} 近 30 天新增 {count} 道错题，该章节存在薄弱环节，建议安排专项复盘",
                        true, 30),
                new DiagnosisRule(
                        "EXAM_RATE_DROP",
                        List.of(new DiagnosisRule.Condition("exam_rate_delta", Operator.LT, 0d)),
                        2, Scope.SUBJECT, Severity.ERROR,
                        "{subject} 最近两次模考得分率连续下滑（{rate1} → {rate2}），建议回看这两次模考的错题分布",
                        true, 40)
        );
    }

    /** 运行时插入第 5 条规则：NFR-M-04 的验证入口，不触碰任何求值代码。 */
    public static List<DiagnosisRule> with(Collection<DiagnosisRule> base, DiagnosisRule extra) {
        List<DiagnosisRule> rules = new ArrayList<>(base);
        rules.add(extra);
        return List.copyOf(rules);
    }
}
