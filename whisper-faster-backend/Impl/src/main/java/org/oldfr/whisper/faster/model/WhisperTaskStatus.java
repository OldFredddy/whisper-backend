package org.oldfr.whisper.faster.model;

public enum WhisperTaskStatus {
    QUEUED,
    RUNNING,
    CANCEL_REQUESTED,
    COMPLETED,
    FAILED,
    CANCELLED
}
