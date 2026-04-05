package org.oldfr.whisper.faster.client;

import org.oldfr.whisper.faster.WhisperTranscriptionService;
import org.oldfr.whisper.faster.configuration.WhisperTranscriptionServiceClientProperties;
import org.oldfr.whisper.faster.model.TranscribePathRequest;
import org.oldfr.whisper.faster.model.TranscribeUploadRequest;
import org.oldfr.whisper.faster.model.TranscriptionResponse;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.Assert;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;

public class WhisperTranscriptionServiceClient implements WhisperTranscriptionService {
    private final RestTemplate restTemplate;
    private final WhisperTranscriptionServiceClientProperties properties;

    public WhisperTranscriptionServiceClient(RestTemplate restTemplate,
                                             WhisperTranscriptionServiceClientProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public TranscriptionResponse transcribeByPath(TranscribePathRequest request) {
        Assert.notNull(request, "request cannot be null");
        return restTemplate.postForObject(
                properties.getBaseUrl() + properties.getPathEndpoint(),
                request,
                TranscriptionResponse.class
        );
    }

    @Override
    public TranscriptionResponse transcribeByUpload(Path file, TranscribeUploadRequest request) {
        Assert.notNull(file, "file cannot be null");
        Assert.notNull(request, "request cannot be null");
        Assert.isTrue(Files.exists(file), "file must exist");

        FileSystemResource fileResource = new FileSystemResource(file);

        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<TranscribeUploadRequest> requestEntity = new HttpEntity<>(request, requestHeaders);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);
        body.add("request", requestEntity);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        return restTemplate.postForObject(
                properties.getBaseUrl() + properties.getUploadEndpoint(),
                new HttpEntity<>(body, headers),
                TranscriptionResponse.class
        );
    }
}


