package ru.liptsoft.demo.observability.dashboard.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ru.liptsoft.demo.observability.dashboard.configuration.ObservabilityProperties;
import ru.liptsoft.demo.observability.dashboard.remote.RemoteBatchJobResponse;
import ru.liptsoft.demo.observability.dashboard.remote.RemoteBatchSnapshotResponse;

@Service
public class RemoteBatchAdminClient {
    private final RestTemplate restTemplate;
    private final ObservabilityProperties properties;

    public RemoteBatchAdminClient(@Qualifier("batchAdminRestTemplate") RestTemplate restTemplate,
                                  ObservabilityProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    public RemoteBatchSnapshotResponse snapshot() {
        return restTemplate.getForObject(
                properties.getBatch().getBaseUrl() + properties.getBatch().getSnapshotPath(),
                RemoteBatchSnapshotResponse.class
        );
    }

    public RemoteBatchJobResponse cancel(String jobId) {
        String path = properties.getBatch().getCancelPathTemplate().replace("{jobId}", jobId);
        return restTemplate.exchange(
                properties.getBatch().getBaseUrl() + path,
                HttpMethod.POST,
                HttpEntity.EMPTY,
                RemoteBatchJobResponse.class
        ).getBody();
    }
}
