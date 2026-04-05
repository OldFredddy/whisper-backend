package ru.liptsoft.demo.observability.dashboard.client;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.web.client.RestTemplate;
import ru.liptsoft.demo.observability.dashboard.ConversationObservabilityService;
import ru.liptsoft.demo.observability.dashboard.client.configuration.ConversationObservabilityServiceClientProperties;
import ru.liptsoft.demo.observability.dashboard.model.DashboardActionResponse;
import ru.liptsoft.demo.observability.dashboard.model.DashboardSnapshotResponse;

import static ru.liptsoft.demo.observability.dashboard.EndpointConstants.BATCH_CANCEL_PATH;
import static ru.liptsoft.demo.observability.dashboard.EndpointConstants.SNAPSHOT_PATH;
import static ru.liptsoft.demo.observability.dashboard.EndpointConstants.WHISPER_CANCEL_PATH;

@Service
public class ConversationObservabilityServiceClient implements ConversationObservabilityService {
    private final RestTemplate restTemplate;
    private final ConversationObservabilityServiceClientProperties properties;

    public ConversationObservabilityServiceClient(RestTemplate restTemplate,
                                                  ConversationObservabilityServiceClientProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public DashboardSnapshotResponse getSnapshot() {
        return restTemplate.getForObject(url(SNAPSHOT_PATH), DashboardSnapshotResponse.class);
    }

    @Override
    public DashboardActionResponse cancelBatchJob(String jobId) {
        Assert.hasText(jobId, "jobId cannot be blank");
        return restTemplate.exchange(
                url(BATCH_CANCEL_PATH.replace("{jobId}", jobId)),
                HttpMethod.POST,
                HttpEntity.EMPTY,
                DashboardActionResponse.class
        ).getBody();
    }

    @Override
    public DashboardActionResponse cancelWhisperTask(String taskId) {
        Assert.hasText(taskId, "taskId cannot be blank");
        return restTemplate.exchange(
                url(WHISPER_CANCEL_PATH.replace("{taskId}", taskId)),
                HttpMethod.POST,
                HttpEntity.EMPTY,
                DashboardActionResponse.class
        ).getBody();
    }

    private String url(String path) {
        return properties.getBaseUrl() + path;
    }
}
