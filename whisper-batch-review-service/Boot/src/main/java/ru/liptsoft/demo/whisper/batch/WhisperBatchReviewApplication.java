package ru.liptsoft.demo.whisper.batch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "ru.liptsoft.demo.whisper.batch")
public class WhisperBatchReviewApplication {
    public static void main(String[] args) {
        SpringApplication.run(WhisperBatchReviewApplication.class, args);
    }
}
