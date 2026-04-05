package ru.liptsoft.demo.observability.dashboard.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ru.liptsoft.demo.observability.dashboard.configuration.ObservabilityProperties;
import ru.liptsoft.demo.observability.dashboard.remote.RemoteWhisperSnapshotResponse;
import ru.liptsoft.demo.observability.dashboard.remote.RemoteWhisperTaskResponse;

@Service
public class RemoteWhisperAdminClient {
    private final RestTemplate restTemplate;
    private final ObservabilityProperties properties;

    public RemoteWhisperAdminClient(@Qualifier("whisperAdminRestTemplate") RestTemplate restTemplate,
                                    ObservabilityProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    public RemoteWhisperSnapshotResponse snapshot() {
        return restTemplate.getForObject(
                properties.getWhisper().getBaseUrl() + properties.getWhisper().getSnapshotPath(),
                RemoteWhisperSnapshotResponse.class
        );
    }

    public RemoteWhisperTaskResponse cancel(String taskId) {
        String path = properties.getWhisper().getCancelPathTemplate().replace("{taskId}", taskId);
        return restTemplate.exchange(
                properties.getWhisper().getBaseUrl() + path,
                HttpMethod.POST,
                HttpEntity.EMPTY,
                RemoteWhisperTaskResponse.class
        ).getBody();
    }
}
