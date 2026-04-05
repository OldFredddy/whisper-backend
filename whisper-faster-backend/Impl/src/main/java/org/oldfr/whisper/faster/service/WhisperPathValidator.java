package org.oldfr.whisper.faster.service;

import org.oldfr.whisper.faster.configuration.WhisperConstants;
import org.oldfr.whisper.faster.model.exception.WhisperInvalidRequestException;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class WhisperPathValidator {
    public void validate(Path path) {
        if (!Files.exists(path)) {
            throw new WhisperInvalidRequestException("Source file does not exist: " + path);
        }
        if (!Files.isRegularFile(path)) {
            throw new WhisperInvalidRequestException("Source path is not a regular file: " + path);
        }
        if (!Files.isReadable(path)) {
            throw new WhisperInvalidRequestException("Source file is not readable: " + path);
        }
        String fileName = path.getFileName().toString().toLowerCase();
        if (!fileName.endsWith(WhisperConstants.WAV_EXTENSION)) {
            throw new WhisperInvalidRequestException("Only .wav files are supported: " + path);
        }
    }
}


