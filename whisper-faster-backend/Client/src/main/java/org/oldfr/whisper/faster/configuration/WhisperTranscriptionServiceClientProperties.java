package org.oldfr.whisper.faster.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "whisper.client")
@Data
public class WhisperTranscriptionServiceClientProperties {
    private String baseUrl = "http://localhost:8020";
    private String uploadEndpoint = "/api/v1/whisper/transcribe/upload";
    private String pathEndpoint = "/api/v1/whisper/transcribe/path";
}


