package ru.liptsoft.demo.observability.dashboard.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Instant;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UpstreamServiceStatus {
    private String name;
    private String baseUrl;
    private boolean reachable;
    private String message;
    private Instant sourceTimestamp;
    private int totalItems;
    private int runningItems;
    private int queuedItems;
    private int cancelRequestedItems;
    private int executorActiveCount;
    private int executorQueueSize;
    private double processCpuLoadPercent;
    private double systemCpuLoadPercent;
    private long heapUsedBytes;
    private long heapCommittedBytes;
    private long heapMaxBytes;
    private String configuredDevice;
    private String configuredComputeType;
    private Integer configuredThreads;
    private String configuredOutputFormat;
    private String executablePath;
}
