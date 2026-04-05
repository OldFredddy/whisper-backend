package ru.liptsoft.demo.whisper.batch.integration.ollama;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;
import ru.liptsoft.demo.whisper.batch.model.LlmModelPreset;
import ru.liptsoft.demo.whisper.batch.util.InterestScoreParser;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class OllamaClient {
    private final RestTemplate restTemplate;
    private final BatchConversationAnalysisProperties properties;
    private final ObjectMapper objectMapper;
    private final InterestScoreParser interestScoreParser;

    public OllamaClient(@Qualifier("ollamaRestTemplate") RestTemplate restTemplate,
                        BatchConversationAnalysisProperties properties,
                        ObjectMapper objectMapper,
                        InterestScoreParser interestScoreParser) {
        this.restTemplate = restTemplate;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.interestScoreParser = interestScoreParser;
    }

    public int score(LlmModelPreset preset, String instruction, String transcription) {
        String response = generateText(preset, instruction, transcription, properties.getOllama().isUseStructuredScoreOutput());
        return interestScoreParser.parse(response);
    }

    public String summarize(LlmModelPreset preset, String instruction, String transcription) {
        return generateText(preset, instruction, transcription, false);
    }

    public String translate(LlmModelPreset preset, String instruction, String transcription) {
        return generateText(preset, instruction, transcription, false);
    }

    private String generateText(LlmModelPreset preset,
                                String instruction,
                                String transcription,
                                boolean jsonOutput) {
        Map<String, Object> request = new LinkedHashMap<>();
        String model = resolveModel(preset);
        request.put("model", model);
        request.put("prompt", composePrompt(instruction, transcription));
        request.put("stream", false);
        request.put("keep_alive", properties.getOllama().getKeepAlive());
        request.put("options", buildOptions());
        if (jsonOutput) {
            request.put("format", "json");
        }

        try {
            String rawResponse = restTemplate.postForObject(
                    properties.getOllama().getBaseUrl() + properties.getOllama().getGenerateEndpoint(),
                    request,
                    String.class
            );
            return extractResponseText(rawResponse);
        } catch (RestClientResponseException e) {
            throw new IllegalStateException(buildOllamaErrorMessage(model, e));
        }
    }

    private Map<String, Object> buildOptions() {
        Map<String, Object> options = new LinkedHashMap<>();
        options.put("temperature", properties.getOllama().getTemperature());
        options.put("num_ctx", properties.getOllama().getNumCtx());
        return options;
    }

    private String composePrompt(String instruction, String transcription) {
        String safeInstruction = StringUtils.hasText(instruction) ? instruction.trim() : "";
        String safeTranscription = StringUtils.hasText(transcription) ? transcription.trim() : "";
        return safeInstruction + "\n\nТранскрибация:\n\"\"\"\n" + safeTranscription + "\n\"\"\"";
    }

    private String resolveModel(LlmModelPreset preset) {
        return preset == LlmModelPreset.QWEN3
                ? properties.getOllama().getQwen3Model()
                : properties.getOllama().getOllamaDefaultModel();
    }

    private String extractResponseText(String rawResponse) {
        if (!StringUtils.hasText(rawResponse)) {
            throw new IllegalStateException("Ollama returned empty response");
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode responseNode = root.path("response");
            if (!responseNode.isMissingNode() && !responseNode.isNull() && responseNode.isValueNode()) {
                return responseNode.asText();
            }
            JsonNode messageContent = root.path("message").path("content");
            if (!messageContent.isMissingNode() && !messageContent.isNull() && messageContent.isValueNode()) {
                return messageContent.asText();
            }
            if (root.isValueNode()) {
                return root.asText();
            }
        } catch (Exception ignored) {
            return rawResponse.trim();
        }
        return rawResponse.trim();
    }

    private String buildOllamaErrorMessage(String model, RestClientResponseException e) {
        String message = extractErrorMessage(e.getResponseBodyAsString());
        String prefix = "Ollama model [" + model + "] HTTP " + e.getRawStatusCode();
        if (StringUtils.hasText(message)) {
            return prefix + ": " + message;
        }
        if (StringUtils.hasText(e.getStatusText())) {
            return prefix + ": " + e.getStatusText();
        }
        return prefix;
    }

    private String extractErrorMessage(String responseBody) {
        if (!StringUtils.hasText(responseBody)) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode errorNode = root.path("error");
            if (!errorNode.isMissingNode() && !errorNode.isNull() && errorNode.isValueNode()) {
                return errorNode.asText();
            }
            JsonNode messageNode = root.path("message");
            if (!messageNode.isMissingNode() && !messageNode.isNull() && messageNode.isValueNode()) {
                return messageNode.asText();
            }
        } catch (Exception ignored) {
            return truncate(responseBody.trim());
        }
        return truncate(responseBody.trim());
    }

    private String truncate(String value) {
        if (!StringUtils.hasText(value) || value.length() <= 2000) {
            return value;
        }
        return value.substring(0, 2000) + "...";
    }
}
