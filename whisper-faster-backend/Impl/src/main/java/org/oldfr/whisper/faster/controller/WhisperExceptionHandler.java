package org.oldfr.whisper.faster.controller;

import lombok.Builder;
import lombok.Value;
import org.oldfr.whisper.faster.model.exception.WhisperExecutionException;
import org.oldfr.whisper.faster.model.exception.WhisperInvalidRequestException;
import org.oldfr.whisper.faster.model.exception.WhisperServiceException;
import org.oldfr.whisper.faster.model.exception.WhisperTaskCancelledException;
import org.oldfr.whisper.faster.model.exception.WhisperTaskNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class WhisperExceptionHandler {
    @ExceptionHandler(WhisperTaskNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleNotFound(WhisperTaskNotFoundException e) {
        return response(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(WhisperInvalidRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleInvalidRequest(WhisperInvalidRequestException e) {
        return response(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidation(MethodArgumentNotValidException e) {
        return response(HttpStatus.BAD_REQUEST, "Validation error");
    }

    @ExceptionHandler(WhisperTaskCancelledException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleCancelled(WhisperTaskCancelledException e) {
        return response(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(WhisperExecutionException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleExecution(WhisperExecutionException e) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
    }

    @ExceptionHandler(WhisperServiceException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleService(WhisperServiceException e) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleIllegalState(IllegalStateException e) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
    }

    private ErrorResponse response(HttpStatus status, String message) {
        return ErrorResponse.builder()
                .timestamp(Instant.now().toString())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .build();
    }

    @Value
    @Builder
    public static class ErrorResponse {
        String timestamp;
        int status;
        String error;
        String message;
    }
}
