package com.yantuji.diagnose;

import com.yantuji.common.BusinessClock;
import com.yantuji.diagnose.persistence.DbResultSink;
import com.yantuji.security.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/diagnose")
public class DiagnoseController {

    private final DiagnoseOrchestrator orchestrator;
    private final DbResultSink resultSink;
    private final BusinessClock clock;

    public DiagnoseController(DiagnoseOrchestrator orchestrator, DbResultSink resultSink,
                              BusinessClock clock) {
        this.orchestrator = orchestrator;
        this.resultSink = resultSink;
        this.clock = clock;
    }

    @PostMapping("/run")
    public Map<String, Object> run(@RequestParam(required = false) String userId,
                                   @RequestParam(required = false) String bizDate) {
        String targetUser = userId == null || userId.isBlank()
                ? UserContext.require() : userId;
        LocalDate date = bizDate == null
                ? clock.today(targetUser)
                : LocalDate.parse(bizDate);
        List<DiagnosisResult> results = orchestrator.run(targetUser, date);
        return response(targetUser, date, results);
    }

    /** 诊断页首屏读取已落库结果；诊断幂等时 run 返回空列表，这里仍能看到消息。 */
    @GetMapping("/results")
    public Map<String, Object> results(
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            LocalDate bizDate) {
        String targetUser = UserContext.require();
        LocalDate date = bizDate == null ? clock.today(targetUser) : bizDate;
        return response(targetUser, date, resultSink.findByUser(targetUser, date));
    }

    private static Map<String, Object> response(String userId, LocalDate date,
                                                List<DiagnosisResult> results) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("userId", userId);
        body.put("bizDate", date.toString());
        body.put("count", results.size());
        body.put("messages", results.stream().map(DiagnosisResult::message).toList());
        body.put("items", results.stream().map(DiagnoseController::item).toList());
        return body;
    }

    private static Map<String, Object> item(DiagnosisResult result) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("ruleCode", result.ruleCode());
        item.put("severity", result.severity().name());
        item.put("scopeKey", result.scopeKey());
        item.put("subject", result.scopeKey() == null || result.scopeKey().isBlank()
                ? "未分类" : result.scopeKey().split("\\|", 2)[0]);
        item.put("message", result.message());
        item.put("studyDate", result.studyDate().toString());
        return item;
    }
}
