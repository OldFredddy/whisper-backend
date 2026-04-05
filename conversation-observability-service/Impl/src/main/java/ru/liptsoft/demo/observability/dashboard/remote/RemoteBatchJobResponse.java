package ru.liptsoft.demo.observability.dashboard.remote;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Instant;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RemoteBatchJobResponse {
    private String id;
    private String clientId;
    private String status;
    private String stage;
    private String currentFileName;
    private String message;
    private int progressPercent;
    private int totalFiles;
    private int processedFiles;
    private int failedFiles;
    private boolean cancelRequested;
    private Instant createdAt;
    private Instant startedAt;
    private Instant finishedAt;
}
