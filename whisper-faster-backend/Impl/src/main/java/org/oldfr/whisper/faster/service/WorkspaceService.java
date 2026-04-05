package org.oldfr.whisper.faster.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.oldfr.whisper.faster.configuration.WhisperApplicationProperties;
import org.oldfr.whisper.faster.configuration.WhisperConstants;
import org.oldfr.whisper.faster.model.exception.WhisperServiceException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceService {
    private final WhisperApplicationProperties properties;

    public Path createWorkspace() {
        Path workspace = properties.getWorkspaceRootDirAsPath().resolve(UUID.randomUUID().toString());
        try {
            Files.createDirectories(workspace);
        } catch (IOException e) {
            throw new WhisperServiceException("Cannot create workspace: " + workspace, e);
        }
        return workspace;
    }

    public Path createProcessOutputDirectory(Path workspace) {
        Path outputDir = workspace.resolve("process-output");
        try {
            Files.createDirectories(outputDir);
        } catch (IOException e) {
            throw new WhisperServiceException("Cannot create process output directory: " + outputDir, e);
        }
        return outputDir;
    }

    public Path saveUploadedFile(MultipartFile file, Path workspace) {
        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename() == null ? "uploaded.wav" : file.getOriginalFilename());
        Path inputDir = workspace.resolve("input");
        try {
            Files.createDirectories(inputDir);
            Path targetFile = inputDir.resolve(originalFilename);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return targetFile;
        } catch (IOException e) {
            throw new WhisperServiceException("Cannot save uploaded file", e);
        }
    }

    public void cleanupQuietly(Path workspace) {
        if (workspace == null || !Files.exists(workspace)) {
            return;
        }
        try (var walk = Files.walk(workspace)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    log.warn("Cannot delete workspace path [{}]: {}", path, e.getMessage());
                }
            });
        } catch (IOException e) {
            log.warn("Cannot walk workspace [{}]: {}", workspace, e.getMessage());
        }
    }
}


