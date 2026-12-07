package com.yantuji.diagnose.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.diagnose.DiagnosisResult;
import com.yantuji.diagnose.EvidenceSnapshot;
import com.yantuji.diagnose.ResultSink;
import com.yantuji.diagnose.Scope;
import com.yantuji.diagnose.Severity;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DbResultSink implements ResultSink {

    private static final Pattern STRING_FIELD = Pattern.compile("\"%s\":\"([^\"]*)\"");
    private static final Pattern NUMBER_FIELD = Pattern.compile("\"%s\":(-?[0-9.]+)");
    private static final Pattern OBJECT_FIELD = Pattern.compile("\"%s\":\\{([^{}]*)\\}");

    private final ResultMapper mapper;

    public DbResultSink(ResultMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public boolean trySave(DiagnosisResult result) {
        ResultEntity entity = new ResultEntity();
        entity.setUserId(result.userId());
        entity.setRuleCode(result.ruleCode());
        entity.setStudyDate(result.studyDate());
        entity.setScopeKey(result.scopeKey());
        entity.setSeverity(result.severity().name());
        entity.setMessage(result.message());
        entity.setEvidenceJson(result.evidence().toJsonLike());
        entity.setGeneratedAt(LocalDateTime.parse(result.evidence().generatedAt()));
        try {
            mapper.insert(entity);
            return true;
        } catch (DuplicateKeyException ex) {
            return false;
        }
    }

    @Override
    public List<DiagnosisResult> findAll() {
        return mapper.selectList(null).stream().map(DbResultSink::toResult).toList();
    }

    @Override
    public List<DiagnosisResult> findByUser(String userId, LocalDate studyDate) {
        return mapper.selectList(new LambdaQueryWrapper<ResultEntity>()
                        .eq(ResultEntity::getUserId, userId)
                        .eq(studyDate != null, ResultEntity::getStudyDate, studyDate)
                        .orderByDesc(ResultEntity::getGeneratedAt))
                .stream().map(DbResultSink::toResult).toList();
    }

    private static DiagnosisResult toResult(ResultEntity entity) {
        return new DiagnosisResult(
                entity.getUserId(), entity.getRuleCode(), entity.getStudyDate(),
                entity.getScopeKey(), Severity.valueOf(entity.getSeverity()),
                entity.getMessage(), parseEvidence(entity.getEvidenceJson()));
    }

    private static EvidenceSnapshot parseEvidence(String json) {
        return new EvidenceSnapshot(
                string(json, "rule_code"),
                numbers(object(json, "metric_values")),
                numbers(object(json, "thresholds")),
                (int) Double.parseDouble(number(json, "window_days")),
                Scope.valueOf(string(json, "scope")),
                string(json, "scope_key"),
                string(json, "generated_at"),
                Map.of());
    }

    private static String string(String json, String key) {
        Matcher matcher = Pattern.compile(String.format(STRING_FIELD.pattern(), key)).matcher(json);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String number(String json, String key) {
        Matcher matcher = Pattern.compile(String.format(NUMBER_FIELD.pattern(), key)).matcher(json);
        return matcher.find() ? matcher.group(1) : "0";
    }

    private static String object(String json, String key) {
        Matcher matcher = Pattern.compile(String.format(OBJECT_FIELD.pattern(), key)).matcher(json);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static Map<String, Double> numbers(String body) {
        Map<String, Double> map = new LinkedHashMap<>();
        Matcher matcher = Pattern.compile("\"([^\"]+)\":(-?[0-9.eE+-]+)").matcher(body);
        while (matcher.find()) {
            map.put(matcher.group(1), Double.parseDouble(matcher.group(2)));
        }
        return map;
    }
}
