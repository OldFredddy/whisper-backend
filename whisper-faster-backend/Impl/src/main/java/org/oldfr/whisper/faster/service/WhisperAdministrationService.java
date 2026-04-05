package org.oldfr.whisper.faster.service;

import org.oldfr.whisper.faster.configuration.WhisperApplicationProperties;
import org.oldfr.whisper.faster.model.WhisperServiceSnapshotResponse;
import org.oldfr.whisper.faster.model.WhisperTaskResponse;
import org.oldfr.whisper.faster.model.WhisperTaskState;
import org.oldfr.whisper.faster.model.WhisperTaskStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;

@Service
public class WhisperAdministrationService {
    private final WhisperTaskRegistry taskRegistry;
    private final ThreadPoolExecutor whisperExecutorService;
    private final SystemLoadService systemLoadService;
    private final WhisperApplicationProperties properties;
    private final long startedAtMillis = System.currentTimeMillis();

    public WhisperAdministrationService(WhisperTaskRegistry taskRegistry,
                                        @Qualifier("whisperExecutorService") ThreadPoolExecutor whisperExecutorService,
                                        SystemLoadService systemLoadService,
                                        WhisperApplicationProperties properties) {
        this.taskRegistry = taskRegistry;
        this.whisperExecutorService = whisperExecutorService;
        this.systemLoadService = systemLoadService;
        this.properties = properties;
    }

    public WhisperServiceSnapshotResponse snapshot() {
        List<WhisperTaskState> tasks = taskRegistry.findAll();
        WhisperServiceSnapshotResponse response = new WhisperServiceSnapshotResponse();
        response.setServiceName("whisper-faster-backend");
        response.setTimestamp(Instant.now());
        response.setUptimeMillis(System.currentTimeMillis() - startedAtMillis);
        response.setTotalTasks(tasks.size());
        response.setQueuedTasks(count(tasks, WhisperTaskStatus.QUEUED));
        response.setRunningTasks(count(tasks, WhisperTaskStatus.RUNNING));
        response.setCancelRequestedTasks(count(tasks, WhisperTaskStatus.CANCEL_REQUESTED));
        response.setCompletedTasks(count(tasks, WhisperTaskStatus.COMPLETED));
        response.setFailedTasks(count(tasks, WhisperTaskStatus.FAILED));
        response.setCancelledTasks(count(tasks, WhisperTaskStatus.CANCELLED));
        response.setTotalStoredOutputs(taskRegistry.countDistinctOutputs());
        response.setTotalKnownClients(taskRegistry.getKnownClientIps().size());
        response.setClientIps(taskRegistry.getKnownClientIps());
        response.setActiveProcesses(taskRegistry.activeProcesses());
        response.setExecutorActiveCount(whisperExecutorService.getActiveCount());
        response.setExecutorQueueSize(whisperExecutorService.getQueue().size());
        response.setExecutorPoolSize(whisperExecutorService.getPoolSize());
        response.setProcessCpuLoadPercent(systemLoadService.processCpuLoadPercent());
        response.setSystemCpuLoadPercent(systemLoadService.systemCpuLoadPercent());
        response.setHeapUsedBytes(systemLoadService.heapUsedBytes());
        response.setHeapCommittedBytes(systemLoadService.heapCommittedBytes());
        response.setHeapMaxBytes(systemLoadService.heapMaxBytes());
        response.setOutputRootDir(properties.getOutputRootDir());
        response.setExecutablePath(properties.getExecutablePath());
        response.setConfiguredDevice(properties.resolveDeviceArgument());
        response.setConfiguredComputeType(properties.resolveComputeTypeArgument());
        response.setConfiguredThreads(properties.getThreads());
        response.setConfiguredOutputFormat(properties.resolveOutputFormatArgument());
        response.setTasks(tasks.stream().map(this::toResponse).toList());
        return response;
    }

    public List<WhisperTaskResponse> getTasks() {
        return taskRegistry.findAll().stream().map(this::toResponse).toList();
    }

    public WhisperTaskResponse getTask(String taskId) {
        return toResponse(taskRegistry.requireById(taskId));
    }

    public WhisperTaskResponse cancel(String taskId) {
        taskRegistry.cancel(taskId);
        return toResponse(taskRegistry.requireById(taskId));
    }

    public WhisperTaskResponse toResponse(WhisperTaskState state) {
        WhisperTaskResponse response = new WhisperTaskResponse();
        response.setId(state.getId());
        response.setClientIp(state.getClientIp());
        response.setSourceType(state.getSourceType());
        response.setSourceFileName(state.getSourceFileName());
        response.setSourcePath(state.getSourcePath());
        response.setModel(state.getModel());
        response.setLanguage(state.getLanguage());
        response.setBeamSize(state.getBeamSize());
        response.setTask(state.getTask());
        response.setEffectiveDevice(state.getEffectiveDevice());
        response.setComputeType(state.getComputeType());
        response.setThreads(state.getThreads());
        response.setOutputFormat(state.getOutputFormat());
        response.setCommandLine(state.getCommandLine());
        response.setProcessOutputTail(state.getProcessOutputTail());
        response.setStatus(state.getStatus());
        response.setMessage(state.getMessage());
        response.setCancelRequested(state.isCancelRequested());
        response.setCancelRequestedAt(state.getCancelRequestedAt());
        response.setCreatedAt(state.getCreatedAt());
        response.setStartedAt(state.getStartedAt());
        response.setFinishedAt(state.getFinishedAt());
        response.setDurationMillis(state.getDurationMillis());
        response.setOutputFilePath(state.getOutputFilePath());
        response.setExitCode(state.getExitCode());
        response.setSuccess(state.isSuccess());
        response.setProcessId(state.getProcessId());
        response.setProcessAlive(state.isProcessAlive());
        response.setWorkerThreadName(state.getWorkerThreadName());
        return response;
    }

    private int count(List<WhisperTaskState> tasks, WhisperTaskStatus status) {
        return (int) tasks.stream().filter(item -> item.getStatus() == status).count();
    }
}
