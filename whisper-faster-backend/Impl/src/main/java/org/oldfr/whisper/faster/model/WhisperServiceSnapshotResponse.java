package org.oldfr.whisper.faster.model;

import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Data
public class WhisperServiceSnapshotResponse {
    private String serviceName;
    private Instant timestamp;
    private long uptimeMillis;
    private int totalTasks;
    private int queuedTasks;
    private int runningTasks;
    private int cancelRequestedTasks;
    private int completedTasks;
    private int failedTasks;
    private int cancelledTasks;
    private long totalStoredOutputs;
    private int totalKnownClients;
    private Set<String> clientIps;
    private int activeProcesses;
    private int executorActiveCount;
    private int executorQueueSize;
    private int executorPoolSize;
    private double processCpuLoadPercent;
    private double systemCpuLoadPercent;
    private long heapUsedBytes;
    private long heapCommittedBytes;
    private long heapMaxBytes;
    private String outputRootDir;
    private String executablePath;
    private String configuredDevice;
    private String configuredComputeType;
    private Integer configuredThreads;
    private String configuredOutputFormat;
    private List<WhisperTaskResponse> tasks = new ArrayList<>();
}
