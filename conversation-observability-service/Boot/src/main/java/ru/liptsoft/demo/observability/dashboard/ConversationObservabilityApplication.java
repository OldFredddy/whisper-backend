package ru.liptsoft.demo.observability.dashboard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "ru.liptsoft.demo.observability.dashboard")
public class ConversationObservabilityApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConversationObservabilityApplication.class, args);
    }
}
