package ru.liptsoft.demo.whisper.batch.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    public OpenAPI batchConversationAnalysisOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Whisper Batch Review Service")
                        .version("1.0.0")
                        .description("Пакетная обработка WAV-каталога через faster-whisper и Ollama"));
    }
}
