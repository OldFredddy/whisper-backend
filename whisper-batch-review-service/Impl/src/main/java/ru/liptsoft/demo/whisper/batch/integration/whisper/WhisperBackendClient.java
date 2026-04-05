package ru.liptsoft.demo.whisper.batch.integration.whisper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;
import ru.liptsoft.demo.whisper.batch.model.WhisperInputMode;
import ru.liptsoft.demo.whisper.batch.model.WhisperModelSize;
import ru.liptsoft.demo.whisper.batch.model.WhisperTranscriptionResult;
import ru.liptsoft.demo.whisper.batch.util.PathMappingResolver;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class WhisperBackendClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(WhisperBackendClient.class);

    private final RestTemplate restTemplate;
    private final BatchConversationAnalysisProperties properties;
    private final ObjectMapper objectMapper;
    private final PathMappingResolver pathMappingResolver;

    public WhisperBackendClient(@Qualifier("whisperRestTemplate") RestTemplate restTemplate,
                                BatchConversationAnalysisProperties properties,
                                ObjectMapper objectMapper,
                                PathMappingResolver pathMappingResolver) {
        this.restTemplate = restTemplate;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.pathMappingResolver = pathMappingResolver;
    }

    public WhisperTranscriptionResult transcribe(Path file,
                                                 WhisperModelSize whisperModelSize,
                                                 WhisperInputMode whisperInputMode,
                                                 String forwardedClientId,
                                                 String requestId) {
        Assert.notNull(file, "file cannot be null");
        Assert.notNull(whisperModelSize, "whisperModelSize cannot be null");
        WhisperInputMode inputMode = whisperInputMode == null
                ? properties.getWhisper().getInputMode()
                : whisperInputMode;
        try {
            return switch (inputMode) {
                case PATH -> transcribeByPath(file, whisperModelSize, forwardedClientId, requestId);
                case UPLOAD -> transcribeByUpload(file, whisperModelSize, forwardedClientId, requestId);
            };
        } catch (RuntimeException runtimeException) {
            WhisperTranscriptionResult recovered = tryRecoverCompletedTask(requestId, forwardedClientId);
            if (recovered != null) {
                LOGGER.warn("Recovered whisper task [{}] through internal task snapshot after upstream exception: {}",
                        requestId,
                        runtimeException.getMessage());
                return recovered;
            }
            throw runtimeException;
        }
    }

    private WhisperTranscriptionResult transcribeByPath(Path file,
                                                        WhisperModelSize whisperModelSize,
                                                        String forwardedClientId,
                                                        String requestId) {
        try {
            Map<String, Object> request = buildPathRequestPayload(file, whisperModelSize);
            HttpHeaders headers = defaultJsonHeaders(forwardedClientId, requestId);
            ResponseEntity<String> response = restTemplate.exchange(
                    properties.getWhisper().getBaseUrl() + properties.getWhisper().getPathEndpoint(),
                    HttpMethod.POST,
                    new HttpEntity<>(request, headers),
                    String.class
            );
            return parseResponse(response.getBody());
        } catch (RestClientResponseException e) {
            throw new IllegalStateException(buildBackendErrorMessage(e, requestId));
        }
    }

    private WhisperTranscriptionResult transcribeByUpload(Path file,
                                                          WhisperModelSize whisperModelSize,
                                                          String forwardedClientId,
                                                          String requestId) {
        try {
            HttpHeaders requestHeaders = defaultJsonHeaders(forwardedClientId, requestId);

            Map<String, Object> request = buildUploadRequestPayload(whisperModelSize);
            HttpEntity<String> requestEntity;
            try {
                requestEntity = new HttpEntity<>(objectMapper.writeValueAsString(request), requestHeaders);
            } catch (IOException e) {
                throw new IllegalStateException("Unable to serialize whisper upload request", e);
            }

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add(properties.getWhisper().getUploadFilePartName(), new FileSystemResource(file));
            body.add(properties.getWhisper().getUploadRequestPartName(), requestEntity);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            copyForwardingHeaders(headers, forwardedClientId, requestId);

            ResponseEntity<String> response = restTemplate.exchange(
                    properties.getWhisper().getBaseUrl() + properties.getWhisper().getUploadEndpoint(),
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    String.class
            );
            return parseResponse(response.getBody());
        } catch (RestClientResponseException e) {
            throw new IllegalStateException(buildBackendErrorMessage(e, requestId));
        }
    }

    private Map<String, Object> buildPathRequestPayload(Path file, WhisperModelSize whisperModelSize) {
        Map<String, Object> request = new LinkedHashMap<>(properties.getWhisper().getDefaultRequestFields());
        putIfConfigured(request, properties.getWhisper().getPathFieldName(), file.toAbsolutePath().normalize().toString());
        putIfConfigured(request, properties.getWhisper().getParametersFieldName(), buildParametersPayload(whisperModelSize));
        return request;
    }

    private Map<String, Object> buildUploadRequestPayload(WhisperModelSize whisperModelSize) {
        Map<String, Object> request = new LinkedHashMap<>(properties.getWhisper().getDefaultRequestFields());
        putIfConfigured(request, properties.getWhisper().getParametersFieldName(), buildParametersPayload(whisperModelSize));
        return request;
    }

    private Map<String, Object> buildParametersPayload(WhisperModelSize whisperModelSize) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        putIfConfigured(parameters, properties.getWhisper().getModelFieldName(), whisperModelSize.getValue());
        if (shouldSendLanguage(properties.getWhisper().getDefaultLanguage())) {
            putIfConfigured(parameters, properties.getWhisper().getLanguageFieldName(), properties.getWhisper().getDefaultLanguage().trim());
        }
        putIfConfigured(parameters, properties.getWhisper().getBeamSizeFieldName(), properties.getWhisper().getDefaultBeamSize());
        putIfConfigured(parameters, properties.getWhisper().getTaskFieldName(), trimToNull(properties.getWhisper().getDefaultTask()));
        BigDecimal temperature = properties.getWhisper().getDefaultTemperature();
        putIfConfigured(parameters, properties.getWhisper().getTemperatureFieldName(), temperature);
        putIfConfigured(parameters, properties.getWhisper().getInitialPromptFieldName(), trimToNull(properties.getWhisper().getDefaultInitialPrompt()));
        if (!properties.getWhisper().getAdditionalArguments().isEmpty()) {
            putIfConfigured(parameters, properties.getWhisper().getAdditionalArgumentsFieldName(), properties.getWhisper().getAdditionalArguments());
        }
        return parameters;
    }

    private boolean shouldSendLanguage(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        String trimmed = value.trim();
        return !"auto".equalsIgnoreCase(trimmed) && !"detect".equalsIgnoreCase(trimmed);
    }

    private HttpHeaders defaultJsonHeaders(String forwardedClientId, String requestId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        copyForwardingHeaders(headers, forwardedClientId, requestId);
        return headers;
    }

    private void copyForwardingHeaders(HttpHeaders headers, String forwardedClientId, String requestId) {
        if (StringUtils.hasText(forwardedClientId)) {
            headers.add(properties.getWhisper().getForwardedForHeaderName(), forwardedClientId);
        }
        if (StringUtils.hasText(requestId)) {
            headers.add(properties.getWhisper().getRequestIdHeaderName(), requestId);
        }
    }

    private void putIfConfigured(Map<String, Object> target, String key, Object value) {
        if (StringUtils.hasText(key) && value != null) {
            target.put(key, value);
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private WhisperTranscriptionResult parseResponse(String rawResponse) {
        if (!StringUtils.hasText(rawResponse)) {
            throw new IllegalStateException("Whisper backend returned empty response");
        }
        String trimmed = rawResponse.trim();
        JsonNode root = tryParseJson(trimmed);

        if (root != null) {
            String transcriptionText = findString(root, properties.getWhisper().getResponseTextJsonPointers());
            String transcriptionPath = findString(root, properties.getWhisper().getResponsePathJsonPointers());

            if (StringUtils.hasText(transcriptionText)) {
                return new WhisperTranscriptionResult(trimmed, transcriptionText, resolvePathIfExists(transcriptionPath));
            }
            if (StringUtils.hasText(transcriptionPath)) {
                return readTranscriptionFromPath(trimmed, transcriptionPath);
            }
            if (root.isValueNode()) {
                return fromMaybePathOrText(trimmed, root.asText());
            }
        }

        return fromMaybePathOrText(trimmed, trimmed);
    }

    private WhisperTranscriptionResult fromMaybePathOrText(String rawResponse, String value) {
        String stripped = stripQuotes(value);
        String resolvedPath = resolvePathIfExists(stripped);
        if (resolvedPath != null) {
            return readTranscriptionFromPath(rawResponse, resolvedPath);
        }
        return new WhisperTranscriptionResult(rawResponse, stripped, null);
    }

    private WhisperTranscriptionResult readTranscriptionFromPath(String rawResponse, String transcriptionPath) {
        String localPath = pathMappingResolver.resolveToLocalPath(stripQuotes(transcriptionPath));
        Path filePath = toExistingPath(localPath);
        if (filePath == null) {
            throw new IllegalStateException("Whisper transcription file not found: " + localPath);
        }
        try {
            String text = Files.readString(filePath, Charset.forName(properties.getWhisper().getTranscriptionFileCharset()));
            return new WhisperTranscriptionResult(rawResponse, text, filePath.toString());
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read whisper transcription file: " + filePath, e);
        }
    }

    private String resolvePathIfExists(String pathCandidate) {
        if (!StringUtils.hasText(pathCandidate)) {
            return null;
        }
        String resolved = pathMappingResolver.resolveToLocalPath(stripQuotes(pathCandidate));
        return toExistingPath(resolved) != null ? resolved : null;
    }

    private Path toExistingPath(String rawPath) {
        if (!StringUtils.hasText(rawPath)) {
            return null;
        }
        try {
            Path path = Path.of(rawPath).toAbsolutePath().normalize();
            return Files.isRegularFile(path) ? path : null;
        } catch (InvalidPathException e) {
            LOGGER.debug("Unable to interpret [{}] as local path", rawPath, e);
            return null;
        }
    }

    private JsonNode tryParseJson(String rawResponse) {
        try {
            return objectMapper.readTree(rawResponse);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String findString(JsonNode root, Iterable<String> pointers) {
        for (String pointer : pointers) {
            if (!StringUtils.hasText(pointer)) {
                continue;
            }
            JsonNode node = root.at(pointer);
            if (!node.isMissingNode() && !node.isNull() && node.isValueNode()) {
                String text = node.asText();
                if (StringUtils.hasText(text)) {
                    return text;
                }
            }
        }
        return null;
    }

    private String stripQuotes(String value) {
        String stripped = value == null ? null : value.trim();
        if (stripped != null && stripped.length() >= 2 && stripped.startsWith("\"") && stripped.endsWith("\"")) {
            return stripped.substring(1, stripped.length() - 1);
        }
        return stripped;
    }

    private String buildBackendErrorMessage(RestClientResponseException e, String requestId) {
        String backendMessage = extractErrorMessage(e.getResponseBodyAsString());
        String prefix = StringUtils.hasText(requestId)
                ? "Whisper backend task [" + requestId + "] HTTP " + e.getRawStatusCode()
                : "Whisper backend HTTP " + e.getRawStatusCode();
        if (StringUtils.hasText(backendMessage)) {
            return prefix + ": " + backendMessage;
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
            JsonNode messageNode = root.path("message");
            if (!messageNode.isMissingNode() && !messageNode.isNull() && messageNode.isValueNode()) {
                return messageNode.asText();
            }
            JsonNode errorNode = root.path("error");
            if (!errorNode.isMissingNode() && !errorNode.isNull() && errorNode.isValueNode()) {
                return errorNode.asText();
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

    private WhisperTranscriptionResult tryRecoverCompletedTask(String requestId, String forwardedClientId) {
        if (!StringUtils.hasText(requestId) || !StringUtils.hasText(properties.getWhisper().getInternalTasksEndpoint())) {
            return null;
        }

        int attempts = Math.max(1, properties.getWhisper().getRecoveryPollAttempts());
        long delayMillis = Math.max(0L, properties.getWhisper().getRecoveryPollDelay().toMillis());
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                HttpHeaders headers = new HttpHeaders();
                copyForwardingHeaders(headers, forwardedClientId, requestId);
                ResponseEntity<String> response = restTemplate.exchange(
                        properties.getWhisper().getBaseUrl() + properties.getWhisper().getInternalTasksEndpoint() + "/" + requestId,
                        HttpMethod.GET,
                        new HttpEntity<>(headers),
                        String.class
                );
                String rawBody = response.getBody();
                JsonNode root = tryParseJson(rawBody);
                String status = root == null ? null : findString(root, java.util.List.of("/status", "/taskStatus"));
                if ("COMPLETED".equalsIgnoreCase(status)) {
                    return parseResponse(rawBody);
                }
                if ("FAILED".equalsIgnoreCase(status) || "CANCELLED".equalsIgnoreCase(status)) {
                    return null;
                }
            } catch (Exception recoveryException) {
                LOGGER.debug("Unable to recover whisper task [{}] on attempt {}: {}",
                        requestId,
                        attempt,
                        recoveryException.getMessage());
                return null;
            }

            if (attempt < attempts && delayMillis > 0L) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        return null;
    }
}
