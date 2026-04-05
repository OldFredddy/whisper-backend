package ru.liptsoft.demo.observability.dashboard.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Data
@ConfigurationProperties(prefix = "observability")
public class ObservabilityProperties {
    private BatchUpstream batch = new BatchUpstream();
    private WhisperUpstream whisper = new WhisperUpstream();
    private Dashboard dashboard = new Dashboard();

    @Data
    public static class BatchUpstream {
        private String baseUrl = "http://localhost:8080";
        private String snapshotPath = "/api/internal/v1/snapshot";
        private String cancelPathTemplate = "/api/internal/v1/jobs/{jobId}/cancel";
        private Duration connectTimeout = Duration.ofSeconds(3);
        private Duration readTimeout = Duration.ofSeconds(30);
    }

    @Data
    public static class WhisperUpstream {
        private String baseUrl = "http://localhost:8020";
        private String snapshotPath = "/api/internal/v1/snapshot";
        private String cancelPathTemplate = "/api/internal/v1/tasks/{taskId}/cancel";
        private Duration connectTimeout = Duration.ofSeconds(3);
        private Duration readTimeout = Duration.ofSeconds(30);
    }

    @Data
    public static class Dashboard {
        private String uiTitle = "Conversation Observability Dashboard";
        private int pollHintMs = 3000;
        private int maxItemsPerSection = 200;
    }
}
