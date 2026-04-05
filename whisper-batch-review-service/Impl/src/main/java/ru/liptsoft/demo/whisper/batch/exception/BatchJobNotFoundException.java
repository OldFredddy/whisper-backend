package ru.liptsoft.demo.whisper.batch.exception;

public class BatchJobNotFoundException extends RuntimeException {
    public BatchJobNotFoundException(String message) {
        super(message);
    }
}
