package ru.liptsoft.demo.observability.dashboard.client.configuration;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.client.RestTemplate;

@AutoConfiguration
@ComponentScan("ru.liptsoft.demo.observability.dashboard.client")
@EnableConfigurationProperties(ConversationObservabilityServiceClientProperties.class)
public class ConversationObservabilityServiceClientConfiguration {
    @Bean
    public RestTemplate conversationObservabilityRestTemplate(RestTemplateBuilder builder) {
        return builder.build();
    }
}
