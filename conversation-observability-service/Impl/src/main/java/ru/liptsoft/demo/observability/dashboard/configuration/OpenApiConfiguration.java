package ru.liptsoft.demo.observability.dashboard.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    public OpenAPI observabilityOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Conversation Observability Service")
                        .version("1.0.0")
                        .description("Aggregated observability dashboard over whisper batch service and whisper backend"));
    }
}
