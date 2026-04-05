package ru.liptsoft.demo.observability.dashboard.remote;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RemoteBatchSnapshotResponse {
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
    private Set<String> clientIds = new LinkedHashSet<>();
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
    private List<RemoteBatchJobResponse> jobs = new ArrayList<>();
}
