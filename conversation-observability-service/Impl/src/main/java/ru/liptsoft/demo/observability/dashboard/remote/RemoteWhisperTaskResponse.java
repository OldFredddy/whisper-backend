package ru.liptsoft.demo.observability.dashboard.remote;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Instant;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RemoteWhisperTaskResponse {
    private String id;
    private String clientIp;
    private String status;
    private String sourceFileName;
    private String sourcePath;
    private String model;
    private String language;
    private String effectiveDevice;
    private String computeType;
    private Integer threads;
    private String commandLine;
    private String processOutputTail;
    private String message;
    private boolean cancelRequested;
    private boolean processAlive;
    private Long processId;
    private Integer exitCode;
    private String outputFilePath;
    private Instant createdAt;
    private Instant startedAt;
    private Instant finishedAt;
    private Long durationMillis;
}
