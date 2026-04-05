package org.oldfr.whisper.faster.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    public OpenAPI whisperOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Whisper Faster Backend")
                        .version("1.1.0")
                        .description("HTTP backend around faster-whisper with internal observability and cancellation endpoints"));
    }
}
