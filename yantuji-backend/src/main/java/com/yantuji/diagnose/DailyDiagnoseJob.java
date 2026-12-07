package com.yantuji.diagnose;

import com.yantuji.common.BusinessClock;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

public class DailyDiagnoseJob extends QuartzJobBean {

    @Autowired
    private DiagnoseOrchestrator orchestrator;

    @Autowired
    private DiagnoseProperties properties;

    @Autowired
    private BusinessClock clock;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        String userId = properties.userId();
        orchestrator.run(userId, clock.today(userId));
    }
}
