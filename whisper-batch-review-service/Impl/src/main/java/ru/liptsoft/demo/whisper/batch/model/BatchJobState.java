package ru.liptsoft.demo.whisper.batch.model;

import lombok.Data;
import ru.liptsoft.demo.whisper.batch.model.BatchJobStage;
import ru.liptsoft.demo.whisper.batch.model.BatchJobStatus;
import ru.liptsoft.demo.whisper.batch.model.LlmModelPreset;
import ru.liptsoft.demo.whisper.batch.model.WhisperInputMode;
import ru.liptsoft.demo.whisper.batch.model.WhisperModelSize;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

@Data
public class BatchJobState {
    private String id;
    private String clientId;
    private BatchJobStatus status = BatchJobStatus.QUEUED;
    private BatchJobStage stage = BatchJobStage.QUEUED;
    private String directoryPath;
    private WhisperModelSize whisperModelSize;
    private LlmModelPreset llmModelPreset;
    private WhisperInputMode whisperInputMode;
    private boolean recursive;
    private boolean overwriteExisting;
    private boolean stopOnError;
    private String interestingnessPrompt;
    private String summaryPrompt;
    private String translationPrompt;
    private Instant createdAt = Instant.now();
    private Instant startedAt;
    private Instant finishedAt;
    private Instant cancelRequestedAt;
    private String currentFileName;
    private String currentWhisperTaskId;
    private String message;
    private int progressPercent;
    private int totalFiles;
    private int processedFiles;
    private int failedFiles;
    private String outputDirectory;
    private final AtomicBoolean cancelRequested = new AtomicBoolean(false);
    private final List<BatchJobArtifactState> artifacts = new CopyOnWriteArrayList<>();
    private final List<BatchJobFileState> files = new CopyOnWriteArrayList<>();

    public boolean isCancelRequested() {
        return cancelRequested.get();
    }

    public void setCancelRequested(boolean value) {
        cancelRequested.set(value);
    }
}
