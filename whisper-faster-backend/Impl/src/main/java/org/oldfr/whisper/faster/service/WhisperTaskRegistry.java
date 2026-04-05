package org.oldfr.whisper.faster.service;

import org.oldfr.whisper.faster.configuration.WhisperApplicationProperties;
import org.oldfr.whisper.faster.model.TranscriptionParameters;
import org.oldfr.whisper.faster.model.WhisperTaskState;
import org.oldfr.whisper.faster.model.WhisperTaskStatus;
import org.oldfr.whisper.faster.model.exception.WhisperTaskNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Service
public class WhisperTaskRegistry {
    private static final int PROCESS_OUTPUT_TAIL_LIMIT = 4000;

    private final WhisperApplicationProperties properties;
    private final ConcurrentMap<String, WhisperTaskState> tasks = new ConcurrentHashMap<>();

    public WhisperTaskRegistry(WhisperApplicationProperties properties) {
        this.properties = properties;
    }

    public WhisperTaskState registerTask(String requestedTaskId,
                                         String clientIp,
                                         String sourceType,
                                         String sourceFileName,
                                         String sourcePath,
                                         TranscriptionParameters parameters) {
        String taskId = uniqueTaskId(requestedTaskId);
        WhisperTaskState state = new WhisperTaskState();
        state.setId(taskId);
        state.setClientIp(clientIp);
        state.setSourceType(sourceType);
        state.setSourceFileName(sourceFileName);
        state.setSourcePath(sourcePath);
        state.setModel(parameters == null ? null : parameters.getModel());
        state.setLanguage(parameters == null ? null : parameters.getLanguage());
        state.setBeamSize(parameters == null ? null : parameters.getBeamSize());
        state.setTask(parameters == null ? null : parameters.getTask());
        state.setStatus(WhisperTaskStatus.QUEUED);
        state.setMessage("Whisper task queued");
        tasks.put(taskId, state);
        pruneHistoryIfNeeded();
        return state;
    }

    public void attachFuture(String taskId, Future<?> future) {
        WhisperTaskState state = requireById(taskId);
        state.setFuture(future);
    }

    public void attachWorkerThread(String taskId, Thread workerThread) {
        WhisperTaskState state = requireById(taskId);
        state.setWorkerThread(workerThread);
        state.setWorkerThreadName(workerThread == null ? null : workerThread.getName());
    }

    public void markStarted(String taskId) {
        WhisperTaskState state = requireById(taskId);
        state.setStartedAt(Instant.now());
        state.setStatus(WhisperTaskStatus.RUNNING);
        state.setMessage("Whisper task is running");
    }

    public void attachCommand(String taskId,
                              List<String> command,
                              String effectiveDevice,
                              String computeType,
                              Integer threads,
                              String outputFormat) {
        WhisperTaskState state = requireById(taskId);
        state.setEffectiveDevice(effectiveDevice);
        state.setComputeType(computeType);
        state.setThreads(threads);
        state.setOutputFormat(outputFormat);
        state.setCommandLine(formatCommand(command));
    }

    public void attachExitCode(String taskId, Integer exitCode) {
        WhisperTaskState state = requireById(taskId);
        state.setExitCode(exitCode);
    }

    public void attachProcessOutput(String taskId, String processOutput) {
        WhisperTaskState state = requireById(taskId);
        state.setProcessOutputTail(tail(processOutput, PROCESS_OUTPUT_TAIL_LIMIT));
    }

    public void attachProcess(String taskId, Process process) {
        WhisperTaskState state = requireById(taskId);
        state.setProcess(process);
        if (process != null) {
            state.setProcessId(process.pid());
            state.setProcessAlive(process.isAlive());
        }
    }

    public void clearProcess(String taskId) {
        WhisperTaskState state = requireById(taskId);
        Process process = state.getProcess();
        state.setProcessAlive(process != null && process.isAlive());
        if (!state.isProcessAlive()) {
            state.setProcess(null);
        }
    }

    public void markCompleted(String taskId, Path outputFilePath, int exitCode) {
        WhisperTaskState state = requireById(taskId);
        Instant finishedAt = Instant.now();
        state.setFinishedAt(finishedAt);
        state.setDurationMillis(duration(state.getStartedAt(), finishedAt));
        state.setOutputFilePath(outputFilePath == null ? null : outputFilePath.toString());
        state.setExitCode(exitCode);
        state.setSuccess(true);
        state.setStatus(WhisperTaskStatus.COMPLETED);
        state.setMessage("Whisper task completed");
        state.setProcessAlive(false);
    }

    public void markFailed(String taskId, String message) {
        WhisperTaskState state = requireById(taskId);
        Instant finishedAt = Instant.now();
        state.setFinishedAt(finishedAt);
        state.setDurationMillis(duration(state.getStartedAt(), finishedAt));
        state.setSuccess(false);
        state.setStatus(WhisperTaskStatus.FAILED);
        state.setMessage(StringUtils.hasText(message) ? message : "Whisper task failed");
        state.setProcessAlive(false);
    }

    public void markCancelled(String taskId, String message) {
        WhisperTaskState state = requireById(taskId);
        Instant finishedAt = Instant.now();
        state.setFinishedAt(finishedAt);
        state.setDurationMillis(duration(state.getStartedAt(), finishedAt));
        state.setSuccess(false);
        state.setStatus(WhisperTaskStatus.CANCELLED);
        state.setMessage(StringUtils.hasText(message) ? message : "Whisper task cancelled");
        state.setProcessAlive(false);
    }

    public boolean cancel(String taskId) {
        WhisperTaskState state = requireById(taskId);
        if (isTerminal(state.getStatus())) {
            return false;
        }
        state.setCancelRequested(true);
        if (state.getCancelRequestedAt() == null) {
            state.setCancelRequestedAt(Instant.now());
        }
        state.setStatus(WhisperTaskStatus.CANCEL_REQUESTED);
        state.setMessage("Cancellation requested");

        Future<?> future = state.getFuture();
        if (future != null) {
            future.cancel(true);
        }
        Thread workerThread = state.getWorkerThread();
        if (workerThread != null) {
            workerThread.interrupt();
        }
        Process process = state.getProcess();
        destroyProcess(process);
        state.setProcessAlive(process != null && process.isAlive());

        if (state.getStartedAt() == null) {
            markCancelled(taskId, "Whisper task cancelled before start");
        }
        return true;
    }

    public boolean isCancelRequested(String taskId) {
        WhisperTaskState state = tasks.get(taskId);
        return state != null && state.isCancelRequested();
    }

    public WhisperTaskState requireById(String taskId) {
        WhisperTaskState state = tasks.get(taskId);
        if (state == null) {
            throw new WhisperTaskNotFoundException("Whisper task not found: " + taskId);
        }
        return state;
    }

    public List<WhisperTaskState> findAll() {
        return tasks.values().stream()
                .sorted(Comparator.comparing(WhisperTaskState::getCreatedAt).reversed())
                .toList();
    }

    public Set<String> getKnownClientIps() {
        return tasks.values().stream()
                .map(WhisperTaskState::getClientIp)
                .filter(StringUtils::hasText)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    }

    public long countDistinctOutputs() {
        return tasks.values().stream()
                .map(WhisperTaskState::getOutputFilePath)
                .filter(StringUtils::hasText)
                .distinct()
                .count();
    }

    public int activeProcesses() {
        return (int) tasks.values().stream()
                .filter(item -> item.getStatus() == WhisperTaskStatus.RUNNING || item.getStatus() == WhisperTaskStatus.CANCEL_REQUESTED)
                .filter(item -> item.getProcess() != null && item.getProcess().isAlive())
                .count();
    }

    private String uniqueTaskId(String requestedTaskId) {
        String base = StringUtils.hasText(requestedTaskId) ? requestedTaskId.trim() : UUID.randomUUID().toString();
        String candidate = base;
        while (tasks.containsKey(candidate)) {
            candidate = base + "-" + UUID.randomUUID().toString().substring(0, 8);
        }
        return candidate;
    }

    private boolean isTerminal(WhisperTaskStatus status) {
        return status == WhisperTaskStatus.COMPLETED
                || status == WhisperTaskStatus.FAILED
                || status == WhisperTaskStatus.CANCELLED;
    }

    private void destroyProcess(Process process) {
        if (process == null || !process.isAlive()) {
            return;
        }
        process.destroy();
        try {
            if (!process.waitFor(properties.getCancelDestroyGraceSeconds(), TimeUnit.SECONDS) && process.isAlive()) {
                process.destroyForcibly();
            }
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    private long duration(Instant startedAt, Instant finishedAt) {
        if (startedAt == null || finishedAt == null) {
            return 0L;
        }
        return Duration.between(startedAt, finishedAt).toMillis();
    }

    private void pruneHistoryIfNeeded() {
        int limit = properties.getTaskHistoryLimit();
        if (tasks.size() <= limit) {
            return;
        }
        tasks.values().stream()
                .filter(item -> isTerminal(item.getStatus()))
                .sorted(Comparator.comparing(WhisperTaskState::getCreatedAt))
                .limit(Math.max(1, tasks.size() - limit))
                .map(WhisperTaskState::getId)
                .forEach(tasks::remove);
    }

    private String formatCommand(List<String> command) {
        if (command == null || command.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (String token : command) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(quoteToken(token));
        }
        return builder.toString();
    }

    private String quoteToken(String token) {
        if (!StringUtils.hasText(token)) {
            return "\"\"";
        }
        boolean needsQuotes = token.contains(" ") || token.contains("\t") || token.contains("\"");
        if (!needsQuotes) {
            return token;
        }
        return '"' + token.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }

    private String tail(String value, int limit) {
        if (!StringUtils.hasText(value) || value.length() <= limit) {
            return value;
        }
        return "...\n" + value.substring(value.length() - limit);
    }
}
