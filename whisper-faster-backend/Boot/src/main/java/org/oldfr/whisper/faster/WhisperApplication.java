package org.oldfr.whisper.faster;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "org.oldfr.whisper.faster")
public class WhisperApplication {
    public static void main(String[] args) {
        SpringApplication.run(WhisperApplication.class, args);
    }
}


