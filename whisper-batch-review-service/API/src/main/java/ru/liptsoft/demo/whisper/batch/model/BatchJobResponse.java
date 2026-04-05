package ru.liptsoft.demo.whisper.batch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class BatchJobResponse {
    private String id;
    private String clientId;
    private BatchJobStatus status;
    private BatchJobStage stage;
    private String directoryPath;
    private WhisperModelSize whisperModelSize;
    private LlmModelPreset llmModelPreset;
    private WhisperInputMode whisperInputMode;
    private boolean recursive;
    private boolean overwriteExisting;
    private boolean stopOnError;
    private Instant createdAt;
    private Instant startedAt;
    private Instant finishedAt;
    private String currentFileName;
    private String message;
    private boolean cancelRequested;
    private Instant cancelRequestedAt;
    private int progressPercent;
    private int totalFiles;
    private int processedFiles;
    private int failedFiles;
    private String outputDirectory;
    private String zipDownloadUrl;
    private int totalArtifactCount;
    private int displayedArtifactCount;
    private boolean artifactsTruncated;
    private int totalFileResultCount;
    private int displayedFileResultCount;
    private boolean filesTruncated;
    private List<BatchJobArtifact> artifacts = new ArrayList<>();
    private List<BatchJobFileResult> files = new ArrayList<>();
}
