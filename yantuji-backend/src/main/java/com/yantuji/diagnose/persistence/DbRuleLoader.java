package com.yantuji.diagnose.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.diagnose.DiagnosisRule;
import com.yantuji.diagnose.Operator;
import com.yantuji.diagnose.Scope;
import com.yantuji.diagnose.Severity;

import java.util.List;

public final class DbRuleLoader {

    private final RuleMapper mapper;

    public DbRuleLoader(RuleMapper mapper) {
        this.mapper = mapper;
    }

    public List<DiagnosisRule> load() {
        return mapper.selectList(new LambdaQueryWrapper<RuleEntity>()
                        .eq(RuleEntity::getEnabled, true))
                .stream()
                .map(this::toRule)
                .toList();
    }

    private DiagnosisRule toRule(RuleEntity entity) {
        return new DiagnosisRule(
                entity.getRuleCode(),
                List.of(new DiagnosisRule.Condition(
                        entity.getMetric(), operator(entity.getOperator()), entity.getThreshold())),
                entity.getWindowDays(),
                Scope.valueOf(entity.getScope()),
                Severity.valueOf(entity.getSeverity()),
                entity.getMessageTemplate(),
                Boolean.TRUE.equals(entity.getEnabled()),
                entity.getPriority());
    }

    private static Operator operator(String value) {
        for (Operator operator : Operator.values()) {
            if (operator.symbol().equals(value) || operator.name().equalsIgnoreCase(value)) {
                return operator;
            }
        }
        if ("=".equals(value)) {
            return Operator.EQ;
        }
        throw new IllegalArgumentException("未知比较符: " + value);
    }
}
