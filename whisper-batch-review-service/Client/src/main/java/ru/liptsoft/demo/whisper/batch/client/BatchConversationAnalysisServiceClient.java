package ru.liptsoft.demo.whisper.batch.client;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.web.client.RestTemplate;
import ru.liptsoft.demo.whisper.batch.BatchConversationAnalysisService;
import ru.liptsoft.demo.whisper.batch.client.configuration.BatchConversationAnalysisServiceClientProperties;
import ru.liptsoft.demo.whisper.batch.model.BatchJobCreateRequest;
import ru.liptsoft.demo.whisper.batch.model.BatchJobCreatedResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;
import ru.liptsoft.demo.whisper.batch.model.ClientInfoResponse;

import java.util.List;

import static ru.liptsoft.demo.whisper.batch.EndpointConstants.CLIENT_INFO_PATH;
import static ru.liptsoft.demo.whisper.batch.EndpointConstants.JOBS_PATH;
import static ru.liptsoft.demo.whisper.batch.EndpointConstants.JOB_CANCEL_PATH;

@Service
public class BatchConversationAnalysisServiceClient implements BatchConversationAnalysisService {
    private final RestTemplate restTemplate;
    private final BatchConversationAnalysisServiceClientProperties properties;

    public BatchConversationAnalysisServiceClient(RestTemplate restTemplate,
                                                 BatchConversationAnalysisServiceClientProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public BatchJobCreatedResponse create(BatchJobCreateRequest request) {
        Assert.notNull(request, "request cannot be null");
        return restTemplate.postForObject(url(JOBS_PATH), request, BatchJobCreatedResponse.class);
    }

    @Override
    public BatchJobResponse getById(String jobId) {
        Assert.hasText(jobId, "jobId cannot be blank");
        return restTemplate.getForObject(url(JOBS_PATH + "/" + jobId), BatchJobResponse.class);
    }

    @Override
    public List<BatchJobResponse> getMine() {
        return restTemplate.exchange(
                url(JOBS_PATH),
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<BatchJobResponse>>() {
                }
        ).getBody();
    }

    @Override
    public BatchJobResponse cancel(String jobId) {
        Assert.hasText(jobId, "jobId cannot be blank");
        return restTemplate.exchange(
                url(JOBS_PATH + "/" + jobId + "/cancel"),
                HttpMethod.POST,
                HttpEntity.EMPTY,
                BatchJobResponse.class
        ).getBody();
    }

    @Override
    public ClientInfoResponse getCurrentClientInfo() {
        return restTemplate.getForObject(url(CLIENT_INFO_PATH), ClientInfoResponse.class);
    }

    private String url(String path) {
        return properties.getBaseUrl() + path;
    }
}
