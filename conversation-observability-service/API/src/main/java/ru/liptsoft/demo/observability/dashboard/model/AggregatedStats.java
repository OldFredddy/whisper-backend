package ru.liptsoft.demo.observability.dashboard.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AggregatedStats {
    private int uniqueIpCount;
    private int batchKnownClients;
    private int whisperKnownClients;
    private int activeWebSessions;
    private long totalProcessedFiles;
    private long totalStoredTranscriptions;
    private int batchTotalJobs;
    private int batchRunningJobs;
    private int whisperTotalTasks;
    private int whisperRunningTasks;
    private double localProcessCpuLoadPercent;
    private double localSystemCpuLoadPercent;
    private double maxObservedSystemCpuLoadPercent;
}
