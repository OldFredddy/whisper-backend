package ru.liptsoft.demo.observability.dashboard.configuration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan("ru.liptsoft.demo.observability.dashboard")
@EnableConfigurationProperties(ObservabilityProperties.class)
public class ObservabilityImplConfiguration {
}
