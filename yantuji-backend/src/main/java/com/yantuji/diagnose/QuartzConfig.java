package com.yantuji.diagnose;

import com.yantuji.dailystats.DailyStatsJob;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuartzConfig {

    @Bean
    public JobDetail dailyStatsJobDetail() {
        return JobBuilder.newJob(DailyStatsJob.class)
                .withIdentity("dailyStatsJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger dailyStatsTrigger(JobDetail dailyStatsJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(dailyStatsJobDetail)
                .withIdentity("dailyStatsTrigger")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 30 4 * * ?"))
                .build();
    }

    @Bean
    public JobDetail dailyDiagnoseJobDetail() {
        return JobBuilder.newJob(DailyDiagnoseJob.class)
                .withIdentity("dailyDiagnoseJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger dailyDiagnoseTrigger(JobDetail dailyDiagnoseJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(dailyDiagnoseJobDetail)
                .withIdentity("dailyDiagnoseTrigger")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 40 4 * * ?"))
                .build();
    }
}
