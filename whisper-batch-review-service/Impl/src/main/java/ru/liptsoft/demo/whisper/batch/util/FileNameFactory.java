package ru.liptsoft.demo.whisper.batch.util;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

@Component
public class FileNameFactory {
    private static final Set<String> RESERVED_WINDOWS_NAMES = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9"
    );

    public String overviewFileName(Path sourceFile, int interestScore) {
        return scorePrefix(interestScore) + "_" + overviewBaseName(sourceFile);
    }

    public String translationFileName(Path sourceFile, int interestScore) {
        return scorePrefix(interestScore) + "_" + translationBaseName(sourceFile);
    }

    public String overviewBaseName(Path sourceFile) {
        return normalizeBaseName(sourceFile) + " - 1. Обзорно о чем говорили.txt";
    }

    public String translationBaseName(Path sourceFile) {
        return normalizeBaseName(sourceFile) + " - 2. Перевод транскрибации на русский.txt";
    }

    public String manifestFileName() {
        return "job-manifest.json";
    }

    public String zipFileName(String jobId) {
        return "job-" + jobId + "-results.zip";
    }

    private String scorePrefix(int interestScore) {
        int clamped = Math.max(0, Math.min(interestScore, 100));
        return Integer.toString(clamped);
    }

    private String normalizeBaseName(Path sourceFile) {
        String fileName = sourceFile.getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        String baseName = dotIndex > 0 ? fileName.substring(0, dotIndex) : fileName;
        String normalized = baseName.replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("\\s+", " ")
                .trim()
                .replaceAll("[. ]+$", "");
        if (!StringUtils.hasText(normalized)) {
            normalized = "audio";
        }
        if (RESERVED_WINDOWS_NAMES.contains(normalized.toUpperCase(Locale.ROOT))) {
            normalized = normalized + "_file";
        }
        return normalized;
    }
}
