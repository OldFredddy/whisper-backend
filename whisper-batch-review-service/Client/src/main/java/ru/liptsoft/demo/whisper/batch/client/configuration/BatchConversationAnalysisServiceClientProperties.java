package ru.liptsoft.demo.whisper.batch.client.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "conversation-analysis.client")
@Data
public class BatchConversationAnalysisServiceClientProperties {
    private String baseUrl = "http://localhost:8080";
}
