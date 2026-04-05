package org.oldfr.whisper.faster.model.exception;

public class WhisperInvalidRequestException extends WhisperServiceException {
    public WhisperInvalidRequestException(String message) {
        super(message);
    }

    public WhisperInvalidRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}


