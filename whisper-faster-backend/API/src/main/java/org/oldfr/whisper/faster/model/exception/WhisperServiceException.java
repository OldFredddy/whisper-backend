package org.oldfr.whisper.faster.model.exception;

public class WhisperServiceException extends RuntimeException {
    public WhisperServiceException(String message) {
        super(message);
    }

    public WhisperServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}


