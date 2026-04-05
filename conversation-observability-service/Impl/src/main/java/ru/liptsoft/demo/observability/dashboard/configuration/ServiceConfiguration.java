package ru.liptsoft.demo.observability.dashboard.configuration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class ServiceConfiguration {
    @Bean
    @Qualifier("batchAdminRestTemplate")
    public RestTemplate batchAdminRestTemplate(RestTemplateBuilder builder,
                                               ObservabilityProperties properties) {
        return builder
                .setConnectTimeout(properties.getBatch().getConnectTimeout())
                .setReadTimeout(properties.getBatch().getReadTimeout())
                .build();
    }

    @Bean
    @Qualifier("whisperAdminRestTemplate")
    public RestTemplate whisperAdminRestTemplate(RestTemplateBuilder builder,
                                                 ObservabilityProperties properties) {
        return builder
                .setConnectTimeout(properties.getWhisper().getConnectTimeout())
                .setReadTimeout(properties.getWhisper().getReadTimeout())
                .build();
    }
}
