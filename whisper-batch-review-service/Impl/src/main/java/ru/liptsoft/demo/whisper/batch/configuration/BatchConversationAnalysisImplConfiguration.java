package ru.liptsoft.demo.whisper.batch.configuration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan("ru.liptsoft.demo.whisper.batch")
@EnableConfigurationProperties(BatchConversationAnalysisProperties.class)
public class BatchConversationAnalysisImplConfiguration {
}
