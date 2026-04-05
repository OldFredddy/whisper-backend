package ru.liptsoft.demo.observability.dashboard.service;

import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import ru.liptsoft.demo.observability.dashboard.ConversationObservabilityService;
import ru.liptsoft.demo.observability.dashboard.configuration.ObservabilityProperties;
import ru.liptsoft.demo.observability.dashboard.model.AggregatedStats;
import ru.liptsoft.demo.observability.dashboard.model.DashboardActionResponse;
import ru.liptsoft.demo.observability.dashboard.model.DashboardBatchJob;
import ru.liptsoft.demo.observability.dashboard.model.DashboardSnapshotResponse;
import ru.liptsoft.demo.observability.dashboard.model.DashboardWhisperTask;
import ru.liptsoft.demo.observability.dashboard.model.SystemLoadSnapshot;
import ru.liptsoft.demo.observability.dashboard.model.UpstreamServiceStatus;
import ru.liptsoft.demo.observability.dashboard.remote.RemoteBatchJobResponse;
import ru.liptsoft.demo.observability.dashboard.remote.RemoteBatchSnapshotResponse;
import ru.liptsoft.demo.observability.dashboard.remote.RemoteWhisperSnapshotResponse;
import ru.liptsoft.demo.observability.dashboard.remote.RemoteWhisperTaskResponse;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ConversationObservabilityServiceImpl implements ConversationObservabilityService {
    private final RemoteBatchAdminClient remoteBatchAdminClient;
    private final RemoteWhisperAdminClient remoteWhisperAdminClient;
    private final ObservabilityProperties properties;
    private final SystemLoadService systemLoadService;
    private final long startedAtMillis = System.currentTimeMillis();

    public ConversationObservabilityServiceImpl(RemoteBatchAdminClient remoteBatchAdminClient,
                                                RemoteWhisperAdminClient remoteWhisperAdminClient,
                                                ObservabilityProperties properties,
                                                SystemLoadService systemLoadService) {
        this.remoteBatchAdminClient = remoteBatchAdminClient;
        this.remoteWhisperAdminClient = remoteWhisperAdminClient;
        this.properties = properties;
        this.systemLoadService = systemLoadService;
    }

    @Override
    public DashboardSnapshotResponse getSnapshot() {
        DashboardSnapshotResponse response = new DashboardSnapshotResponse();
        response.setTimestamp(Instant.now());
        response.setUptimeMillis(System.currentTimeMillis() - startedAtMillis);
        List<String> warnings = new ArrayList<>();

        RemoteBatchSnapshotResponse batchSnapshot = null;
        RemoteWhisperSnapshotResponse whisperSnapshot = null;

        UpstreamServiceStatus batchStatus = new UpstreamServiceStatus();
        batchStatus.setName("whisper-batch-review-service");
        batchStatus.setBaseUrl(properties.getBatch().getBaseUrl());
        try {
            batchSnapshot = remoteBatchAdminClient.snapshot();
            fillBatchStatus(batchStatus, batchSnapshot);
        } catch (Exception e) {
            batchStatus.setReachable(false);
            batchStatus.setMessage(rootMessage(e));
            warnings.add("Batch service unavailable: " + rootMessage(e));
        }

        UpstreamServiceStatus whisperStatus = new UpstreamServiceStatus();
        whisperStatus.setName("whisper-faster-backend");
        whisperStatus.setBaseUrl(properties.getWhisper().getBaseUrl());
        try {
            whisperSnapshot = remoteWhisperAdminClient.snapshot();
            fillWhisperStatus(whisperStatus, whisperSnapshot);
            if (StringUtils.hasText(whisperSnapshot.getConfiguredDevice())
                    && "gpu".equalsIgnoreCase(whisperSnapshot.getConfiguredDevice())) {
                warnings.add("Whisper backend still reports device=gpu. Use cuda/cpu/auto for whisper-faster.exe.");
            }
        } catch (Exception e) {
            whisperStatus.setReachable(false);
            whisperStatus.setMessage(rootMessage(e));
            warnings.add("Whisper backend unavailable: " + rootMessage(e));
        }

        response.setBatchService(batchStatus);
        response.setWhisperService(whisperStatus);
        response.setWarnings(warnings);
        response.setBatchJobs(mapBatchJobs(batchSnapshot));
        response.setWhisperTasks(mapWhisperTasks(whisperSnapshot));
        response.setAggregated(buildAggregatedStats(batchSnapshot, whisperSnapshot));
        return response;
    }

    @Override
    public DashboardActionResponse cancelBatchJob(String jobId) {
        Assert.hasText(jobId, "jobId cannot be blank");
        try {
            RemoteBatchJobResponse response = remoteBatchAdminClient.cancel(jobId);
            String message = response == null
                    ? "Cancel request sent to batch service"
                    : "Batch job state: " + safe(response.getStatus()) + " / " + safe(response.getMessage());
            return new DashboardActionResponse(Instant.now(), "batch-job", jobId, true, message);
        } catch (Exception e) {
            return new DashboardActionResponse(Instant.now(), "batch-job", jobId, false, rootMessage(e));
        }
    }

    @Override
    public DashboardActionResponse cancelWhisperTask(String taskId) {
        Assert.hasText(taskId, "taskId cannot be blank");
        try {
            RemoteWhisperTaskResponse response = remoteWhisperAdminClient.cancel(taskId);
            String message = response == null
                    ? "Cancel request sent to whisper backend"
                    : "Whisper task state: " + safe(response.getStatus()) + " / " + safe(response.getMessage());
            return new DashboardActionResponse(Instant.now(), "whisper-task", taskId, true, message);
        } catch (Exception e) {
            return new DashboardActionResponse(Instant.now(), "whisper-task", taskId, false, rootMessage(e));
        }
    }

    private void fillBatchStatus(UpstreamServiceStatus status, RemoteBatchSnapshotResponse snapshot) {
        status.setReachable(true);
        status.setMessage("OK");
        status.setSourceTimestamp(snapshot.getTimestamp());
        status.setTotalItems(snapshot.getTotalJobs());
        status.setRunningItems(snapshot.getRunningJobs());
        status.setQueuedItems(snapshot.getQueuedJobs());
        status.setCancelRequestedItems(snapshot.getCancelRequestedJobs());
        status.setExecutorActiveCount(snapshot.getExecutorActiveCount());
        status.setExecutorQueueSize(snapshot.getExecutorQueueSize());
        status.setProcessCpuLoadPercent(snapshot.getProcessCpuLoadPercent());
        status.setSystemCpuLoadPercent(snapshot.getSystemCpuLoadPercent());
        status.setHeapUsedBytes(snapshot.getHeapUsedBytes());
        status.setHeapCommittedBytes(snapshot.getHeapCommittedBytes());
        status.setHeapMaxBytes(snapshot.getHeapMaxBytes());
    }

    private void fillWhisperStatus(UpstreamServiceStatus status, RemoteWhisperSnapshotResponse snapshot) {
        status.setReachable(true);
        status.setMessage("OK");
        status.setSourceTimestamp(snapshot.getTimestamp());
        status.setTotalItems(snapshot.getTotalTasks());
        status.setRunningItems(snapshot.getRunningTasks());
        status.setQueuedItems(snapshot.getQueuedTasks());
        status.setCancelRequestedItems(snapshot.getCancelRequestedTasks());
        status.setExecutorActiveCount(snapshot.getExecutorActiveCount());
        status.setExecutorQueueSize(snapshot.getExecutorQueueSize());
        status.setProcessCpuLoadPercent(snapshot.getProcessCpuLoadPercent());
        status.setSystemCpuLoadPercent(snapshot.getSystemCpuLoadPercent());
        status.setHeapUsedBytes(snapshot.getHeapUsedBytes());
        status.setHeapCommittedBytes(snapshot.getHeapCommittedBytes());
        status.setHeapMaxBytes(snapshot.getHeapMaxBytes());
        status.setConfiguredDevice(snapshot.getConfiguredDevice());
        status.setConfiguredComputeType(snapshot.getConfiguredComputeType());
        status.setConfiguredThreads(snapshot.getConfiguredThreads());
        status.setConfiguredOutputFormat(snapshot.getConfiguredOutputFormat());
        status.setExecutablePath(snapshot.getExecutablePath());
    }

    private AggregatedStats buildAggregatedStats(RemoteBatchSnapshotResponse batchSnapshot,
                                                 RemoteWhisperSnapshotResponse whisperSnapshot) {
        AggregatedStats stats = new AggregatedStats();
        SystemLoadSnapshot local = systemLoadService.snapshot();
        Set<String> uniqueIps = new LinkedHashSet<>();
        if (batchSnapshot != null && batchSnapshot.getClientIds() != null) {
            uniqueIps.addAll(batchSnapshot.getClientIds());
            stats.setBatchKnownClients(batchSnapshot.getTotalKnownClients());
            stats.setActiveWebSessions(batchSnapshot.getActiveWebSocketSessions());
            stats.setTotalProcessedFiles(batchSnapshot.getTotalProcessedFiles());
            stats.setBatchTotalJobs(batchSnapshot.getTotalJobs());
            stats.setBatchRunningJobs(batchSnapshot.getRunningJobs() + batchSnapshot.getCancelRequestedJobs());
        }
        if (whisperSnapshot != null && whisperSnapshot.getClientIps() != null) {
            uniqueIps.addAll(whisperSnapshot.getClientIps());
            stats.setWhisperKnownClients(whisperSnapshot.getTotalKnownClients());
            stats.setTotalStoredTranscriptions(whisperSnapshot.getTotalStoredOutputs());
            stats.setWhisperTotalTasks(whisperSnapshot.getTotalTasks());
            stats.setWhisperRunningTasks(whisperSnapshot.getRunningTasks() + whisperSnapshot.getCancelRequestedTasks());
        }
        stats.setUniqueIpCount(uniqueIps.size());
        stats.setLocalProcessCpuLoadPercent(local.getProcessCpuLoadPercent());
        stats.setLocalSystemCpuLoadPercent(local.getSystemCpuLoadPercent());
        stats.setMaxObservedSystemCpuLoadPercent(max(
                local.getSystemCpuLoadPercent(),
                batchSnapshot == null ? 0.0d : batchSnapshot.getSystemCpuLoadPercent(),
                whisperSnapshot == null ? 0.0d : whisperSnapshot.getSystemCpuLoadPercent()
        ));
        return stats;
    }

    private List<DashboardBatchJob> mapBatchJobs(RemoteBatchSnapshotResponse snapshot) {
        if (snapshot == null || snapshot.getJobs() == null) {
            return List.of();
        }
        return snapshot.getJobs().stream()
                .limit(properties.getDashboard().getMaxItemsPerSection())
                .map(this::mapBatchJob)
                .toList();
    }

    private List<DashboardWhisperTask> mapWhisperTasks(RemoteWhisperSnapshotResponse snapshot) {
        if (snapshot == null || snapshot.getTasks() == null) {
            return List.of();
        }
        return snapshot.getTasks().stream()
                .limit(properties.getDashboard().getMaxItemsPerSection())
                .map(this::mapWhisperTask)
                .toList();
    }

    private DashboardBatchJob mapBatchJob(RemoteBatchJobResponse item) {
        DashboardBatchJob mapped = new DashboardBatchJob();
        mapped.setId(item.getId());
        mapped.setClientId(item.getClientId());
        mapped.setStatus(item.getStatus());
        mapped.setStage(item.getStage());
        mapped.setProgressPercent(item.getProgressPercent());
        mapped.setTotalFiles(item.getTotalFiles());
        mapped.setProcessedFiles(item.getProcessedFiles());
        mapped.setFailedFiles(item.getFailedFiles());
        mapped.setCurrentFileName(item.getCurrentFileName());
        mapped.setMessage(item.getMessage());
        mapped.setCancelRequested(item.isCancelRequested());
        mapped.setCreatedAt(item.getCreatedAt());
        mapped.setStartedAt(item.getStartedAt());
        mapped.setFinishedAt(item.getFinishedAt());
        return mapped;
    }

    private DashboardWhisperTask mapWhisperTask(RemoteWhisperTaskResponse item) {
        DashboardWhisperTask mapped = new DashboardWhisperTask();
        mapped.setId(item.getId());
        mapped.setClientIp(item.getClientIp());
        mapped.setStatus(item.getStatus());
        mapped.setSourceFileName(item.getSourceFileName());
        mapped.setSourcePath(item.getSourcePath());
        mapped.setModel(item.getModel());
        mapped.setLanguage(item.getLanguage());
        mapped.setEffectiveDevice(item.getEffectiveDevice());
        mapped.setComputeType(item.getComputeType());
        mapped.setThreads(item.getThreads());
        mapped.setCommandLine(item.getCommandLine());
        mapped.setProcessOutputTail(item.getProcessOutputTail());
        mapped.setMessage(item.getMessage());
        mapped.setCancelRequested(item.isCancelRequested());
        mapped.setProcessAlive(item.isProcessAlive());
        mapped.setProcessId(item.getProcessId());
        mapped.setExitCode(item.getExitCode());
        mapped.setOutputFilePath(item.getOutputFilePath());
        mapped.setCreatedAt(item.getCreatedAt());
        mapped.setStartedAt(item.getStartedAt());
        mapped.setFinishedAt(item.getFinishedAt());
        mapped.setDurationMillis(item.getDurationMillis());
        return mapped;
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return safe(StringUtils.hasText(message) ? message : throwable.getClass().getSimpleName());
    }

    private double max(double a, double b, double c) {
        return Math.max(a, Math.max(b, c));
    }

    private String safe(String value) {
        return StringUtils.hasText(value) ? value : "n/a";
    }
}
