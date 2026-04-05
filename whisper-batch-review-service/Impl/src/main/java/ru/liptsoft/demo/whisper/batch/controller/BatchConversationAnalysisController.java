package ru.liptsoft.demo.whisper.batch.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.liptsoft.demo.whisper.batch.BatchConversationAnalysisService;
import ru.liptsoft.demo.whisper.batch.model.ArtifactType;
import ru.liptsoft.demo.whisper.batch.model.BatchJobArtifactState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobCreateRequest;
import ru.liptsoft.demo.whisper.batch.model.BatchJobCreatedResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;
import ru.liptsoft.demo.whisper.batch.model.ClientInfoResponse;
import ru.liptsoft.demo.whisper.batch.service.ArtifactDownloadService;
import ru.liptsoft.demo.whisper.batch.util.ClientIdResolver;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.springframework.http.HttpStatus.CREATED;
import static ru.liptsoft.demo.whisper.batch.EndpointConstants.CLIENT_INFO_PATH;
import static ru.liptsoft.demo.whisper.batch.EndpointConstants.JOB_ARTIFACT_DOWNLOAD_PATH;
import static ru.liptsoft.demo.whisper.batch.EndpointConstants.JOB_CANCEL_PATH;
import static ru.liptsoft.demo.whisper.batch.EndpointConstants.JOBS_PATH;

@RestController
@RequiredArgsConstructor
public class BatchConversationAnalysisController {
    private final BatchConversationAnalysisService service;
    private final ArtifactDownloadService artifactDownloadService;
    private final ClientIdResolver clientIdResolver;

    @Operation(summary = "Get current client IP-based session id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Success")
    })
    @GetMapping(CLIENT_INFO_PATH)
    public ClientInfoResponse getCurrentClientInfo() {
        return service.getCurrentClientInfo();
    }

    @Operation(summary = "Create batch processing job")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    @PostMapping(JOBS_PATH)
    @ResponseStatus(CREATED)
    public BatchJobCreatedResponse create(@RequestBody @Valid BatchJobCreateRequest request) {
        return service.create(request);
    }

    @Operation(summary = "Get jobs for current IP/client")
    @GetMapping(JOBS_PATH)
    public List<BatchJobResponse> getMine() {
        return service.getMine();
    }

    @Operation(summary = "Get job by id for current IP/client")
    @GetMapping(JOBS_PATH + "/{jobId}")
    public BatchJobResponse getById(@PathVariable String jobId) {
        return service.getById(jobId);
    }

    @Operation(summary = "Cancel job for current IP/client")
    @PostMapping(JOBS_PATH + JOB_CANCEL_PATH)
    public BatchJobResponse cancel(@PathVariable String jobId) {
        return service.cancel(jobId);
    }

    @Operation(summary = "Download generated artifact")
    @GetMapping(JOBS_PATH + JOB_ARTIFACT_DOWNLOAD_PATH)
    public ResponseEntity<Resource> downloadArtifact(@PathVariable String jobId,
                                                     @PathVariable String artifactId) {
        String clientId = clientIdResolver.resolveCurrentClientId();
        BatchJobArtifactState artifact = artifactDownloadService.getOwnedArtifact(clientId, jobId, artifactId);
        FileSystemResource resource = new FileSystemResource(artifact.getAbsolutePath());
        MediaType mediaType = resolveMediaType(artifact.getType());

        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(artifact.getSizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(artifact.getFileName(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(resource);
    }

    private MediaType resolveMediaType(ArtifactType type) {
        return switch (type) {
            case MANIFEST_JSON -> MediaType.APPLICATION_JSON;
            case ZIP_ARCHIVE -> MediaType.parseMediaType("application/zip");
            default -> MediaType.parseMediaType("text/plain;charset=UTF-8");
        };
    }
}
