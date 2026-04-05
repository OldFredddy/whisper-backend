package ru.liptsoft.demo.observability.dashboard.client.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "conversation-observability.client")
@Data
public class ConversationObservabilityServiceClientProperties {
    private String baseUrl = "http://localhost:8090";
}
