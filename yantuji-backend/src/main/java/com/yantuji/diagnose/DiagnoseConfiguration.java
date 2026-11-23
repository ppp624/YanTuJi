package com.yantuji.diagnose;

import com.yantuji.diagnose.persistence.DbResultSink;
import com.yantuji.diagnose.persistence.DbRuleLoader;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(DiagnoseProperties.class)
public class DiagnoseConfiguration {

    @Bean
    public DbResultSink dbResultSink(com.yantuji.diagnose.persistence.ResultMapper mapper) {
        return new DbResultSink(mapper);
    }

    @Bean
    public DbRuleLoader dbRuleLoader(com.yantuji.diagnose.persistence.RuleMapper mapper) {
        return new DbRuleLoader(mapper);
    }

    @Bean
    public DiagnosisEngine diagnosisEngine(DbResultSink sink) {
        return new DiagnosisEngine(sink);
    }
}
