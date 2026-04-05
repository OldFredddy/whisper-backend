package ru.liptsoft.demo.whisper.batch.integration.whisper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;
import ru.liptsoft.demo.whisper.batch.model.WhisperInputMode;
import ru.liptsoft.demo.whisper.batch.model.WhisperModelSize;
import ru.liptsoft.demo.whisper.batch.model.WhisperTranscriptionResult;
import ru.liptsoft.demo.whisper.batch.util.PathMappingResolver;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WhisperBackendClientTest {
    @Test
    void shouldSendNestedParametersForPathRequest() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();

        BatchConversationAnalysisProperties properties = new BatchConversationAnalysisProperties();
        properties.getWhisper().setBaseUrl("http://localhost:8020");
        properties.getWhisper().setDefaultLanguage("auto");
        properties.getWhisper().setDefaultTask("transcribe");
        properties.getWhisper().setDefaultBeamSize(5);

        WhisperBackendClient subject = new WhisperBackendClient(
                restTemplate,
                properties,
                new ObjectMapper(),
                new PathMappingResolver(properties)
        );

        Path sourceFile = Path.of("data", "sample.wav").toAbsolutePath().normalize();

        server.expect(requestTo("http://localhost:8020/api/v1/whisper/transcribe/path"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Forwarded-For", "127.0.0.1"))
                .andExpect(header("X-Request-ID", "job-1"))
                .andExpect(jsonPath("$.path").value(sourceFile.toString()))
                .andExpect(jsonPath("$.parameters.model").value("medium"))
                .andExpect(jsonPath("$.parameters.beamSize").value(5))
                .andExpect(jsonPath("$.parameters.task").value("transcribe"))
                .andExpect(jsonPath("$.parameters.language").doesNotExist())
                .andRespond(withSuccess("{\"text\":\"hello\"}", MediaType.APPLICATION_JSON));

        WhisperTranscriptionResult result = subject.transcribe(
                sourceFile,
                WhisperModelSize.MEDIUM,
                WhisperInputMode.PATH,
                "127.0.0.1",
                "job-1"
        );

        assertThat(result.getTranscriptionText()).isEqualTo("hello");
        server.verify();
    }

    @Test
    void shouldExposeReadableBackendErrorMessage() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();

        BatchConversationAnalysisProperties properties = new BatchConversationAnalysisProperties();
        properties.getWhisper().setBaseUrl("http://localhost:8020");

        WhisperBackendClient subject = new WhisperBackendClient(
                restTemplate,
                properties,
                new ObjectMapper(),
                new PathMappingResolver(properties)
        );

        server.expect(requestTo("http://localhost:8020/api/v1/whisper/transcribe/path"))
                .andRespond(withServerError().body("{\"message\":\"Whisper process finished with exit code 1. Output: ValueError: unsupported device gpu\"}").contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> subject.transcribe(
                Path.of("data", "sample.wav").toAbsolutePath().normalize(),
                WhisperModelSize.MEDIUM,
                WhisperInputMode.PATH,
                "127.0.0.1",
                "job-42"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Whisper backend task [job-42] HTTP 500")
                .hasMessageContaining("unsupported device gpu")
                .doesNotHaveMessageContaining("{\"message\"");
    }
}
