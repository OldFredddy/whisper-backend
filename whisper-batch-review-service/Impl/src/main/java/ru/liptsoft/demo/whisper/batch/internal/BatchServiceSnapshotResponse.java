package ru.liptsoft.demo.whisper.batch.internal;

import lombok.Data;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
public class BatchServiceSnapshotResponse {
    private String serviceName;
    private Instant timestamp;
    private long uptimeMillis;
    private int totalJobs;
    private int queuedJobs;
    private int runningJobs;
    private int cancelRequestedJobs;
    private int completedJobs;
    private int completedWithErrorsJobs;
    private int failedJobs;
    private int cancelledJobs;
    private long totalProcessedFiles;
    private long totalFailedFiles;
    private int totalKnownClients;
    private int activeWebSocketSessions;
    private int activeWebSocketClients;
    private int executorActiveCount;
    private int executorQueueSize;
    private int executorPoolSize;
    private double processCpuLoadPercent;
    private double systemCpuLoadPercent;
    private long heapUsedBytes;
    private long heapCommittedBytes;
    private long heapMaxBytes;
    private List<String> clientIds = new ArrayList<>();
    private List<BatchJobResponse> jobs = new ArrayList<>();
}
