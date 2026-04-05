package ru.liptsoft.demo.whisper.batch.model;

public enum BatchJobStatus {
    QUEUED,
    RUNNING,
    CANCEL_REQUESTED,
    COMPLETED,
    COMPLETED_WITH_ERRORS,
    FAILED,
    CANCELLED
}
