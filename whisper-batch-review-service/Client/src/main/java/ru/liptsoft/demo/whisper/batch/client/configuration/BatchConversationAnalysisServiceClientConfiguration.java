package ru.liptsoft.demo.whisper.batch.client.configuration;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.client.RestTemplate;

@AutoConfiguration
@ComponentScan("ru.liptsoft.demo.whisper.batch.client")
@EnableConfigurationProperties(BatchConversationAnalysisServiceClientProperties.class)
public class BatchConversationAnalysisServiceClientConfiguration {
    @Bean
    public RestTemplate batchConversationAnalysisRestTemplate(RestTemplateBuilder builder) {
        return builder.build();
    }
}
