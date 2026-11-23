package com.yantuji.diagnose;

import java.util.List;

/**
 * FR-08-01：规则以数据形式定义，十个字段全部被求值器消费，不存在说明性字段。
 * 一条规则可含多个 Condition，按 AND 组合；求值器不感知 ruleCode 的含义。
 */
public record DiagnosisRule(String ruleCode,
                            List<Condition> conditions,
                            int windowDays,
                            Scope scope,
                            Severity severity,
                            String messageTemplate,
                            boolean enabled,
                            int priority) {

    public record Condition(String metric, Operator operator, double threshold) {
    }

    public DiagnosisRule {
        if (ruleCode == null || ruleCode.isBlank()) {
            throw new IllegalArgumentException("rule_code 不能为空");
        }
        if (conditions == null || conditions.isEmpty()) {
            throw new IllegalArgumentException("规则至少需要一个条件");
        }
        conditions = List.copyOf(conditions);
    }

    public DiagnosisRule withEnabled(boolean value) {
        return new DiagnosisRule(ruleCode, conditions, windowDays, scope, severity,
                messageTemplate, value, priority);
    }

    public DiagnosisRule withPriority(int value) {
        return new DiagnosisRule(ruleCode, conditions, windowDays, scope, severity,
                messageTemplate, enabled, value);
    }
}
