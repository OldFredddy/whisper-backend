package org.oldfr.whisper.faster.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.oldfr.whisper.faster.configuration.WhisperConstants;
import org.oldfr.whisper.faster.model.InternalTranscriptionResult;
import org.oldfr.whisper.faster.model.TranscribePathRequest;
import org.oldfr.whisper.faster.model.TranscribeUploadRequest;
import org.oldfr.whisper.faster.model.TranscriptionParameters;
import org.oldfr.whisper.faster.model.TranscriptionResponse;
import org.oldfr.whisper.faster.model.WhisperTaskStatus;
import org.oldfr.whisper.faster.model.exception.WhisperTaskCancelledException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;

@Slf4j
@Service
@RequiredArgsConstructor
public class WhisperRecognitionServiceImpl implements WhisperRecognitionService {
    private final WorkspaceService workspaceService;
    private final WhisperPathValidator whisperPathValidator;
    private final FasterWhisperProcessService fasterWhisperProcessService;
    private final OutputStorageService outputStorageService;
    private final ThreadPoolExecutor whisperExecutorService;
    private final WhisperTaskRegistry whisperTaskRegistry;

    @Override
    public TranscriptionResponse transcribeUpload(MultipartFile file,
                                                  TranscribeUploadRequest request,
                                                  String clientIp,
                                                  String requestId) {
        Path workspace = workspaceService.createWorkspace();
        try {
            Path sourceFile = workspaceService.saveUploadedFile(file, workspace);
            whisperPathValidator.validate(sourceFile);
            String sourceFileName = file.getOriginalFilename() == null
                    ? sourceFile.getFileName().toString()
                    : file.getOriginalFilename();
            String taskId = whisperTaskRegistry.registerTask(
                    requestId,
                    clientIp,
                    WhisperConstants.SOURCE_TYPE_UPLOAD,
                    sourceFileName,
                    null,
                    request.getParameters()
            ).getId();
            return submitAndWait(
                    taskId,
                    sourceFile,
                    sourceFileName,
                    null,
                    request.getParameters(),
                    clientIp,
                    WhisperConstants.SOURCE_TYPE_UPLOAD,
                    workspace
            );
        } finally {
            workspaceService.cleanupQuietly(workspace);
        }
    }

    @Override
    public TranscriptionResponse transcribePath(TranscribePathRequest request,
                                                String clientIp,
                                                String requestId) {
        Path workspace = workspaceService.createWorkspace();
        try {
            Path sourceFile = Path.of(request.getPath());
            whisperPathValidator.validate(sourceFile);
            String taskId = whisperTaskRegistry.registerTask(
                    requestId,
                    clientIp,
                    WhisperConstants.SOURCE_TYPE_PATH,
                    sourceFile.getFileName().toString(),
                    request.getPath(),
                    request.getParameters()
            ).getId();
            return submitAndWait(
                    taskId,
                    sourceFile,
                    sourceFile.getFileName().toString(),
                    request.getPath(),
                    request.getParameters(),
                    clientIp,
                    WhisperConstants.SOURCE_TYPE_PATH,
                    workspace
            );
        } finally {
            workspaceService.cleanupQuietly(workspace);
        }
    }

    private TranscriptionResponse submitAndWait(String taskId,
                                                Path sourceFile,
                                                String sourceFileName,
                                                String sourcePath,
                                                TranscriptionParameters parameters,
                                                String clientIp,
                                                String sourceType,
                                                Path workspace) {
        if (whisperTaskRegistry.isCancelRequested(taskId)) {
            throw new WhisperTaskCancelledException("Whisper task cancelled before submit: " + taskId);
        }
        Future<TranscriptionResponse> future;
        try {
            future = whisperExecutorService.submit(
                    () -> execute(taskId, sourceFile, sourceFileName, sourcePath, parameters, clientIp, sourceType, workspace)
            );
        } catch (RuntimeException e) {
            whisperTaskRegistry.markFailed(taskId, rootMessage(e));
            throw e;
        }
        whisperTaskRegistry.attachFuture(taskId, future);
        try {
            return future.get();
        } catch (CancellationException e) {
            whisperTaskRegistry.markCancelled(taskId, "Whisper task cancelled");
            throw new WhisperTaskCancelledException("Whisper task cancelled: " + taskId, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            whisperTaskRegistry.cancel(taskId);
            throw new WhisperTaskCancelledException("Whisper task interrupted: " + taskId, e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("Whisper task failed", cause);
        }
    }

    private TranscriptionResponse execute(String taskId,
                                          Path sourceFile,
                                          String sourceFileName,
                                          String sourcePath,
                                          TranscriptionParameters parameters,
                                          String clientIp,
                                          String sourceType,
                                          Path workspace) {
        whisperTaskRegistry.attachWorkerThread(taskId, Thread.currentThread());
        if (whisperTaskRegistry.isCancelRequested(taskId)) {
            throw new WhisperTaskCancelledException("Whisper task cancelled before start: " + taskId);
        }
        whisperTaskRegistry.markStarted(taskId);
        Instant startedAt = Instant.now();
        try {
            Path processOutputDir = workspaceService.createProcessOutputDirectory(workspace);
            InternalTranscriptionResult result = fasterWhisperProcessService.transcribe(taskId, sourceFile, parameters, processOutputDir);
            Path storedOutputFile = outputStorageService.store(clientIp, sourceFileName, result.getText());
            Instant finishedAt = Instant.now();
            whisperTaskRegistry.markCompleted(taskId, storedOutputFile, result.getExitCode());

            return TranscriptionResponse.builder()
                    .taskId(taskId)
                    .taskStatus(WhisperTaskStatus.COMPLETED.name())
                    .message("Whisper task completed")
                    .sourceType(sourceType)
                    .sourceFileName(sourceFileName)
                    .sourcePath(sourcePath)
                    .clientIp(clientIp)
                    .outputFilePath(storedOutputFile.toString())
                    .text(result.getText())
                    .exitCode(result.getExitCode())
                    .success(true)
                    .startedAt(startedAt.toString())
                    .finishedAt(finishedAt.toString())
                    .durationMillis(Duration.between(startedAt, finishedAt).toMillis())
                    .build();
        } catch (WhisperTaskCancelledException e) {
            whisperTaskRegistry.markCancelled(taskId, e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            if (whisperTaskRegistry.isCancelRequested(taskId) || Thread.currentThread().isInterrupted()) {
                whisperTaskRegistry.markCancelled(taskId, rootMessage(e));
                throw new WhisperTaskCancelledException("Whisper task cancelled: " + taskId, e);
            }
            whisperTaskRegistry.markFailed(taskId, rootMessage(e));
            throw e;
        } finally {
            whisperTaskRegistry.clearProcess(taskId);
            whisperTaskRegistry.attachWorkerThread(taskId, null);
        }
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return StringUtils.hasText(current.getMessage()) ? current.getMessage() : throwable.getClass().getSimpleName();
    }
}
