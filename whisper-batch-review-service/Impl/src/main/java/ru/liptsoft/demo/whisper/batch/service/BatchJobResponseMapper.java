package ru.liptsoft.demo.whisper.batch.service;

import org.springframework.stereotype.Component;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;
import ru.liptsoft.demo.whisper.batch.model.ArtifactType;
import ru.liptsoft.demo.whisper.batch.model.BatchJobArtifact;
import ru.liptsoft.demo.whisper.batch.model.BatchJobArtifactState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobFileResult;
import ru.liptsoft.demo.whisper.batch.model.BatchJobFileState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static ru.liptsoft.demo.whisper.batch.EndpointConstants.JOBS_PATH;

@Component
public class BatchJobResponseMapper {
    private final BatchConversationAnalysisProperties properties;

    public BatchJobResponseMapper(BatchConversationAnalysisProperties properties) {
        this.properties = properties;
    }

    public BatchJobResponse toSummaryResponse(BatchJobState state) {
        return map(state, 0, 0, false);
    }

    public BatchJobResponse toDetailResponse(BatchJobState state) {
        return map(
                state,
                Math.max(0, properties.getProcessing().getArtifactPreviewLimit()),
                Math.max(0, properties.getProcessing().getFilePreviewLimit()),
                true
        );
    }

    private BatchJobResponse map(BatchJobState state,
                                 int artifactPreviewLimit,
                                 int filePreviewLimit,
                                 boolean includePreviews) {
        BatchJobResponse response = new BatchJobResponse();
        response.setId(state.getId());
        response.setClientId(state.getClientId());
        response.setStatus(state.getStatus());
        response.setStage(state.getStage());
        response.setDirectoryPath(state.getDirectoryPath());
        response.setWhisperModelSize(state.getWhisperModelSize());
        response.setLlmModelPreset(state.getLlmModelPreset());
        response.setWhisperInputMode(state.getWhisperInputMode());
        response.setRecursive(state.isRecursive());
        response.setOverwriteExisting(state.isOverwriteExisting());
        response.setStopOnError(state.isStopOnError());
        response.setCreatedAt(state.getCreatedAt());
        response.setStartedAt(state.getStartedAt());
        response.setFinishedAt(state.getFinishedAt());
        response.setCancelRequested(state.isCancelRequested());
        response.setCancelRequestedAt(state.getCancelRequestedAt());
        response.setCurrentFileName(state.getCurrentFileName());
        response.setMessage(state.getMessage());
        response.setProgressPercent(state.getProgressPercent());
        response.setTotalFiles(state.getTotalFiles());
        response.setProcessedFiles(state.getProcessedFiles());
        response.setFailedFiles(state.getFailedFiles());
        response.setOutputDirectory(state.getOutputDirectory());
        response.setZipDownloadUrl(state.getArtifacts().stream()
                .filter(artifact -> artifact.getType() == ArtifactType.ZIP_ARCHIVE)
                .findFirst()
                .map(artifact -> buildArtifactUrl(state.getId(), artifact.getId()))
                .orElse(null));

        List<BatchJobArtifactState> allArtifacts = state.getArtifacts().stream()
                .sorted(Comparator.comparing(BatchJobArtifactState::getRelativePath, Comparator.nullsLast(String::compareTo)))
                .toList();
        response.setTotalArtifactCount(allArtifacts.size());

        List<BatchJobFileState> allFiles = new ArrayList<>(state.getFiles());
        response.setTotalFileResultCount(allFiles.size());

        if (!includePreviews) {
            response.setDisplayedArtifactCount(0);
            response.setArtifactsTruncated(!allArtifacts.isEmpty());
            response.setDisplayedFileResultCount(0);
            response.setFilesTruncated(!allFiles.isEmpty());
            return response;
        }

        List<BatchJobArtifactState> artifactPreview = selectArtifactPreview(allArtifacts, artifactPreviewLimit);
        response.setArtifacts(artifactPreview.stream().map(artifact -> toArtifact(state, artifact)).toList());
        response.setDisplayedArtifactCount(artifactPreview.size());
        response.setArtifactsTruncated(artifactPreview.size() < allArtifacts.size());

        List<BatchJobFileState> filePreview = selectFilePreview(allFiles, filePreviewLimit);
        response.setFiles(filePreview.stream().map(file -> toFileResult(state, file)).toList());
        response.setDisplayedFileResultCount(filePreview.size());
        response.setFilesTruncated(filePreview.size() < allFiles.size());
        return response;
    }

    private List<BatchJobArtifactState> selectArtifactPreview(List<BatchJobArtifactState> allArtifacts, int previewLimit) {
        if (allArtifacts.isEmpty()) {
            return List.of();
        }
        List<BatchJobArtifactState> serviceArtifacts = allArtifacts.stream()
                .filter(this::isServiceArtifact)
                .toList();
        List<BatchJobArtifactState> fileArtifacts = allArtifacts.stream()
                .filter(item -> !isServiceArtifact(item))
                .toList();

        List<BatchJobArtifactState> preview = new ArrayList<>(serviceArtifacts);
        if (previewLimit > 0 && !fileArtifacts.isEmpty()) {
            int fromIndex = Math.max(0, fileArtifacts.size() - previewLimit);
            preview.addAll(fileArtifacts.subList(fromIndex, fileArtifacts.size()));
        }
        return preview;
    }

    private boolean isServiceArtifact(BatchJobArtifactState artifact) {
        return artifact.getType() == ArtifactType.ZIP_ARCHIVE || artifact.getType() == ArtifactType.MANIFEST_JSON;
    }

    private List<BatchJobFileState> selectFilePreview(List<BatchJobFileState> allFiles, int previewLimit) {
        if (allFiles.isEmpty() || previewLimit <= 0) {
            return List.of();
        }
        int fromIndex = Math.max(0, allFiles.size() - previewLimit);
        List<BatchJobFileState> tail = new ArrayList<>(allFiles.subList(fromIndex, allFiles.size()));
        java.util.Collections.reverse(tail);
        return tail;
    }

    private BatchJobArtifact toArtifact(BatchJobState job, BatchJobArtifactState artifact) {
        BatchJobArtifact response = new BatchJobArtifact();
        response.setId(artifact.getId());
        response.setType(artifact.getType());
        response.setFileName(artifact.getFileName());
        response.setRelativePath(artifact.getRelativePath());
        response.setSizeBytes(artifact.getSizeBytes());
        response.setDownloadUrl(buildArtifactUrl(job.getId(), artifact.getId()));
        return response;
    }

    private BatchJobFileResult toFileResult(BatchJobState job, BatchJobFileState state) {
        BatchJobFileResult response = new BatchJobFileResult();
        response.setSourceFileName(state.getSourceFileName());
        response.setSourceRelativePath(state.getSourceRelativePath());
        response.setStatus(state.getStatus());
        response.setInterestingnessScore(state.getInterestingnessScore());
        response.setKeywordMatchOverride(state.isKeywordMatchOverride());
        response.setMatchedKeyword(state.getMatchedKeyword());
        response.setTranscriptionFilePath(state.getTranscriptionFilePath());
        response.setOverviewFileName(state.getOverviewFileName());
        response.setOverviewDownloadUrl(buildArtifactUrl(job.getId(), state.getOverviewArtifactId()));
        response.setTranslationFileName(state.getTranslationFileName());
        response.setTranslationDownloadUrl(buildArtifactUrl(job.getId(), state.getTranslationArtifactId()));
        response.setErrorMessage(state.getErrorMessage());
        return response;
    }

    public String buildArtifactUrl(String jobId, String artifactId) {
        if (jobId == null || artifactId == null) {
            return null;
        }
        return JOBS_PATH + "/" + jobId + "/artifacts/" + artifactId;
    }
}
