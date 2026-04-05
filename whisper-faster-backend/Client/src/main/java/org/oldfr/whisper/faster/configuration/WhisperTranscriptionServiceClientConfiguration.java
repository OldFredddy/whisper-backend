package org.oldfr.whisper.faster.configuration;

import org.oldfr.whisper.faster.WhisperTranscriptionService;
import org.oldfr.whisper.faster.client.WhisperTranscriptionServiceClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@AutoConfiguration
@EnableConfigurationProperties(WhisperTranscriptionServiceClientProperties.class)
public class WhisperTranscriptionServiceClientConfiguration {
    @Bean
    public RestTemplate whisperRestTemplate(RestTemplateBuilder builder) {
        return builder.build();
    }

    @Bean
    public WhisperTranscriptionService whisperTranscriptionService(RestTemplate whisperRestTemplate,
                                                                  WhisperTranscriptionServiceClientProperties properties) {
        return new WhisperTranscriptionServiceClient(whisperRestTemplate, properties);
    }
}


