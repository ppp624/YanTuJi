package com.yantuji.diagnose;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * BR-07 / §7.2：诊断结果落库时固化当时的指标值与阈值，展示时读快照而非重算。
 * 字段含 metric_value、threshold、window_days、scope、generated_at，另存模板变量本值。
 * 全部字段为不可变副本；TC-07 验证原始数据变更后证据不变。
 */
public record EvidenceSnapshot(String ruleCode,
                               Map<String, Double> metricValues,
                               Map<String, Double> thresholds,
                               int windowDays,
                               Scope scope,
                               String scopeKey,
                               String generatedAt,
                               Map<String, String> templateVars) {

    public EvidenceSnapshot {
        metricValues = Map.copyOf(new LinkedHashMap<>(metricValues));
        thresholds = Map.copyOf(new LinkedHashMap<>(thresholds));
        templateVars = Map.copyOf(new LinkedHashMap<>(templateVars));
    }

    /** 不依赖 Jackson 的 JSON 风格序列化；真实工程中写入 MySQL evidence_json 字段。 */
    public String toJsonLike() {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"rule_code\":\"").append(ruleCode).append("\"");
        sb.append(",\"metric_values\":").append(mapToString(metricValues));
        sb.append(",\"thresholds\":").append(mapToString(thresholds));
        sb.append(",\"window_days\":").append(windowDays);
        sb.append(",\"scope\":\"").append(scope).append("\"");
        sb.append(",\"scope_key\":\"").append(scopeKey).append("\"");
        sb.append(",\"generated_at\":\"").append(generatedAt).append("\"");
        sb.append("}");
        return sb.toString();
    }

    private static String mapToString(Map<String, ?> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, ?> e : map.entrySet()) {
            if (!first) {
                sb.append(",");
            }
            first = false;
            sb.append("\"").append(e.getKey()).append("\":");
            Object v = e.getValue();
            if (v instanceof String s) {
                sb.append("\"").append(s).append("\"");
            } else {
                sb.append(v);
            }
        }
        return sb.append("}").toString();
    }
}
