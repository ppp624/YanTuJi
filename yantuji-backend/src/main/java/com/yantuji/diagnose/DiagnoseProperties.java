package com.yantuji.diagnose;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "yantuji.diagnose")
public record DiagnoseProperties(String userId, List<String> subjects, List<String> chapterKeys) {
}
