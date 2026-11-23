package com.yantuji.diagnose;

import java.time.LocalDate;

/** FR-08-03 诊断结果。幂等键在原文 (user_id, rule_code, study_date) 上补 scopeKey（plan.md D-13）。 */
public record DiagnosisResult(String userId,
                              String ruleCode,
                              LocalDate studyDate,
                              String scopeKey,
                              Severity severity,
                              String message,
                              EvidenceSnapshot evidence) {

    public String idempotencyKey() {
        return userId + "|" + ruleCode + "|" + scopeKey + "|" + studyDate;
    }
}
