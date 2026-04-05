package org.oldfr.whisper.faster.model;

import lombok.Data;

import java.time.Instant;
import java.util.concurrent.Future;

@Data
public class WhisperTaskState {
    private String id;
    private String clientIp;
    private String sourceType;
    private String sourceFileName;
    private String sourcePath;
    private String model;
    private String language;
    private Integer beamSize;
    private String task;
    private String effectiveDevice;
    private String computeType;
    private Integer threads;
    private String outputFormat;
    private String commandLine;
    private String processOutputTail;
    private WhisperTaskStatus status = WhisperTaskStatus.QUEUED;
    private String message;
    private boolean cancelRequested;
    private Instant cancelRequestedAt;
    private Instant createdAt = Instant.now();
    private Instant startedAt;
    private Instant finishedAt;
    private Long durationMillis;
    private String outputFilePath;
    private Integer exitCode;
    private boolean success;
    private Long processId;
    private boolean processAlive;
    private String workerThreadName;
    private transient Future<?> future;
    private transient Thread workerThread;
    private transient Process process;
}
