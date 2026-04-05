package org.oldfr.whisper.faster.model;

import lombok.Builder;
import lombok.Value;

import java.io.Serial;
import java.io.Serializable;

@Value
@Builder
public class TranscriptionResponse implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    String taskId;
    String taskStatus;
    String message;
    String sourceType;
    String sourceFileName;
    String sourcePath;
    String clientIp;
    String outputFilePath;
    String text;
    int exitCode;
    boolean success;
    String startedAt;
    String finishedAt;
    long durationMillis;
}
