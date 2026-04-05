package org.oldfr.whisper.faster.model.exception;

public class WhisperExecutionException extends WhisperServiceException {
    public WhisperExecutionException(String message) {
        super(message);
    }

    public WhisperExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}


