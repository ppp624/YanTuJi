package com.yantuji.diagnose;

import org.quartz.JobExecutionContext;
import org.springframework.scheduling.quartz.QuartzJobBean;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class DailyDiagnoseJob extends QuartzJobBean {

    private final DiagnoseOrchestrator orchestrator;
    private final DiagnoseProperties properties;

    public DailyDiagnoseJob(DiagnoseOrchestrator orchestrator, DiagnoseProperties properties) {
        this.orchestrator = orchestrator;
        this.properties = properties;
    }

    @Override
    protected void executeInternal(JobExecutionContext context) {
        LocalDate bizDate = BusinessDate.of(LocalDateTime.now());
        orchestrator.run(properties.userId(), bizDate);
    }
}
