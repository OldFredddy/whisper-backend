package ru.liptsoft.demo.whisper.batch.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;

@Service
public class WhisperBackendControlClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(WhisperBackendControlClient.class);

    private final RestTemplate whisperRestTemplate;
    private final BatchConversationAnalysisProperties properties;

    public WhisperBackendControlClient(@Qualifier("whisperRestTemplate") RestTemplate whisperRestTemplate,
                                      BatchConversationAnalysisProperties properties) {
        this.whisperRestTemplate = whisperRestTemplate;
        this.properties = properties;
    }

    public void cancelTaskIfPossible(String taskId, String clientId) {
        if (!StringUtils.hasText(taskId)) {
            return;
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (StringUtils.hasText(clientId)) {
                headers.add(properties.getWhisper().getForwardedForHeaderName(), clientId);
            }
            whisperRestTemplate.exchange(
                    properties.getWhisper().getBaseUrl()
                            + properties.getWhisper().getInternalTasksEndpoint()
                            + "/" + taskId + "/cancel",
                    HttpMethod.POST,
                    new HttpEntity<>(null, headers),
                    Void.class
            );
        } catch (Exception e) {
            LOGGER.warn("Unable to request whisper task cancellation [{}]: {}", taskId, e.getMessage());
        }
    }
}
