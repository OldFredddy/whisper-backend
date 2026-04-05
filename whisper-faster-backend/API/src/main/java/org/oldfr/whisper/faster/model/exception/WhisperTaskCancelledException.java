package org.oldfr.whisper.faster.model.exception;

public class WhisperTaskCancelledException extends WhisperServiceException {
    public WhisperTaskCancelledException(String message) {
        super(message);
    }

    public WhisperTaskCancelledException(String message, Throwable cause) {
        super(message, cause);
    }
}
