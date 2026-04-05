package ru.liptsoft.demo.observability.dashboard.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DashboardSnapshotResponse {
    private Instant timestamp;
    private long uptimeMillis;
    private AggregatedStats aggregated = new AggregatedStats();
    private UpstreamServiceStatus batchService = new UpstreamServiceStatus();
    private UpstreamServiceStatus whisperService = new UpstreamServiceStatus();
    private List<String> warnings = new ArrayList<>();
    private List<DashboardBatchJob> batchJobs = new ArrayList<>();
    private List<DashboardWhisperTask> whisperTasks = new ArrayList<>();
}
