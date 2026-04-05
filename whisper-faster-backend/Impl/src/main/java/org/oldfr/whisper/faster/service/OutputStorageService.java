package org.oldfr.whisper.faster.service;

import lombok.RequiredArgsConstructor;
import org.oldfr.whisper.faster.configuration.WhisperApplicationProperties;
import org.oldfr.whisper.faster.configuration.WhisperConstants;
import org.oldfr.whisper.faster.model.exception.WhisperServiceException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OutputStorageService {
    private static final Set<String> RESERVED_WINDOWS_NAMES = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9"
    );

    private final WhisperApplicationProperties properties;
    private final ClientIpResolver clientIpResolver;

    public Path store(String clientIp, String sourceFileName, String text) {
        Path outputDirectory = properties.getOutputRootDirAsPath().resolve(clientIpResolver.toDirectoryName(clientIp));
        try {
            Files.createDirectories(outputDirectory);
            Path targetFile = resolveUniqueOutputFile(outputDirectory, sourceFileName);
            Files.writeString(targetFile, text, StandardCharsets.UTF_8);
            return targetFile;
        } catch (IOException e) {
            throw new WhisperServiceException("Cannot store transcription output", e);
        }
    }

    private Path resolveUniqueOutputFile(Path outputDirectory, String sourceFileName) throws IOException {
        String normalizedBaseName = normalizeBaseName(sourceFileName);
        Path candidate = outputDirectory.resolve(normalizedBaseName + WhisperConstants.TXT_EXTENSION);
        if (!Files.exists(candidate)) {
            return candidate;
        }
        int counter = 1;
        while (true) {
            Path nextCandidate = outputDirectory.resolve(normalizedBaseName + "_" + counter + WhisperConstants.TXT_EXTENSION);
            if (!Files.exists(nextCandidate)) {
                return nextCandidate;
            }
            counter++;
        }
    }

    private String normalizeBaseName(String sourceFileName) {
        String safeName = StringUtils.hasText(sourceFileName) ? sourceFileName : "transcription.wav";
        int index = safeName.lastIndexOf('.');
        String baseName = index > 0 ? safeName.substring(0, index) : safeName;
        String normalized = baseName.replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("\\s+", " ")
                .trim()
                .replaceAll("[. ]+$", "");
        if (!StringUtils.hasText(normalized)) {
            normalized = "transcription";
        }
        if (RESERVED_WINDOWS_NAMES.contains(normalized.toUpperCase(Locale.ROOT))) {
            normalized = normalized + "_file";
        }
        return normalized;
    }
}
