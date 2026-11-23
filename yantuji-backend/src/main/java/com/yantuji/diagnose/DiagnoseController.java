package com.yantuji.diagnose;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/diagnose")
public class DiagnoseController {

    private final DiagnoseOrchestrator orchestrator;
    private final DiagnoseProperties properties;

    public DiagnoseController(DiagnoseOrchestrator orchestrator, DiagnoseProperties properties) {
        this.orchestrator = orchestrator;
        this.properties = properties;
    }

    @PostMapping("/run")
    public Map<String, Object> run(@RequestParam(required = false) String userId,
                                   @RequestParam(required = false) String bizDate) {
        String targetUser = userId == null ? properties.userId() : userId;
        LocalDate date = bizDate == null
                ? BusinessDate.of(LocalDateTime.now())
                : LocalDate.parse(bizDate);
        List<DiagnosisResult> results = orchestrator.run(targetUser, date);
        return Map.of(
                "userId", targetUser,
                "bizDate", date.toString(),
                "count", results.size(),
                "messages", results.stream().map(DiagnosisResult::message).toList());
    }
}
