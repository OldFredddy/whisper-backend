package ru.liptsoft.demo.whisper.batch.exception;

public class BatchJobCancelledException extends RuntimeException {
    public BatchJobCancelledException(String message) {
        super(message);
    }

    public BatchJobCancelledException(String message, Throwable cause) {
        super(message, cause);
    }
}
