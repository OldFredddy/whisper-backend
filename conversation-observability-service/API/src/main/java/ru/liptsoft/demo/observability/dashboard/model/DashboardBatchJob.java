package ru.liptsoft.demo.observability.dashboard.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Instant;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DashboardBatchJob {
    private String id;
    private String clientId;
    private String status;
    private String stage;
    private int progressPercent;
    private int totalFiles;
    private int processedFiles;
    private int failedFiles;
    private String currentFileName;
    private String message;
    private boolean cancelRequested;
    private Instant createdAt;
    private Instant startedAt;
    private Instant finishedAt;
}
