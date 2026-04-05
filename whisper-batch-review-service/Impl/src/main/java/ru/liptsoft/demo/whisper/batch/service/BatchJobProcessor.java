package ru.liptsoft.demo.whisper.batch.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;
import ru.liptsoft.demo.whisper.batch.exception.BatchJobCancelledException;
import ru.liptsoft.demo.whisper.batch.model.ArtifactType;
import ru.liptsoft.demo.whisper.batch.model.BatchJobArtifactState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobFileState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobItemStatus;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobStage;
import ru.liptsoft.demo.whisper.batch.model.BatchJobState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobStatus;
import ru.liptsoft.demo.whisper.batch.model.WhisperTranscriptionResult;
import ru.liptsoft.demo.whisper.batch.store.InMemoryBatchJobStore;
import ru.liptsoft.demo.whisper.batch.util.FileNameFactory;
import ru.liptsoft.demo.whisper.batch.util.ZipArchiveBuilder;
import ru.liptsoft.demo.whisper.batch.websocket.ProgressNotifier;
import ru.liptsoft.demo.whisper.batch.integration.ollama.OllamaClient;
import ru.liptsoft.demo.whisper.batch.integration.whisper.WhisperBackendClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Service
public class BatchJobProcessor {
    private static final Logger LOGGER = LoggerFactory.getLogger(BatchJobProcessor.class);

    private final ExecutorService batchJobExecutor;
    private final BatchConversationAnalysisProperties properties;
    private final InMemoryBatchJobStore store;
    private final WhisperBackendClient whisperBackendClient;
    private final OllamaClient ollamaClient;
    private final FileNameFactory fileNameFactory;
    private final ZipArchiveBuilder zipArchiveBuilder;
    private final BatchJobResponseMapper responseMapper;
    private final ProgressNotifier progressNotifier;
    private final ObjectMapper objectMapper;
    private final BatchJobExecutionRegistry executionRegistry;
    private final KeywordOverrideService keywordOverrideService;

    public BatchJobProcessor(@Qualifier("batchJobExecutor") ExecutorService batchJobExecutor,
                             BatchConversationAnalysisProperties properties,
                             InMemoryBatchJobStore store,
                             WhisperBackendClient whisperBackendClient,
                             OllamaClient ollamaClient,
                             FileNameFactory fileNameFactory,
                             ZipArchiveBuilder zipArchiveBuilder,
                             BatchJobResponseMapper responseMapper,
                             ProgressNotifier progressNotifier,
                             ObjectMapper objectMapper,
                             BatchJobExecutionRegistry executionRegistry,
                             KeywordOverrideService keywordOverrideService) {
        this.batchJobExecutor = batchJobExecutor;
        this.properties = properties;
        this.store = store;
        this.whisperBackendClient = whisperBackendClient;
        this.ollamaClient = ollamaClient;
        this.fileNameFactory = fileNameFactory;
        this.zipArchiveBuilder = zipArchiveBuilder;
        this.responseMapper = responseMapper;
        this.progressNotifier = progressNotifier;
        this.objectMapper = objectMapper;
        this.executionRegistry = executionRegistry;
        this.keywordOverrideService = keywordOverrideService;
    }

    public void submit(BatchJobState job) {
        store.save(job);
        publish(job);
        Future<?> future = batchJobExecutor.submit(() -> {
            try {
                process(job);
            } finally {
                executionRegistry.unregister(job.getId());
                job.setCurrentWhisperTaskId(null);
            }
        });
        executionRegistry.register(job.getId(), future);
    }

    private void process(BatchJobState job) {
        try {
            throwIfCancelled(job);
            Path sourceDirectory = Path.of(job.getDirectoryPath()).toAbsolutePath().normalize();
            Path outputDirectory = resolveOutputDirectory(sourceDirectory, job);
            Files.createDirectories(outputDirectory);
            job.setOutputDirectory(outputDirectory.toString());
            job.setStatus(BatchJobStatus.RUNNING);
            job.setStartedAt(Instant.now());
            job.setProgressPercent(2);
            updateStage(job, BatchJobStage.SCANNING_DIRECTORY, "Сканирую каталог с WAV-файлами");

            List<Path> inputFiles = scanInputFiles(sourceDirectory, job.isRecursive());
            job.setTotalFiles(inputFiles.size());
            throwIfCancelled(job);

            if (inputFiles.isEmpty()) {
                packageArtifacts(job, outputDirectory);
                completeJob(job, "WAV-файлы не найдены, задача завершена");
                return;
            }

            int processed = 0;
            for (Path sourceFile : inputFiles) {
                throwIfCancelled(job);
                BatchJobFileState fileState = createFileState(sourceDirectory, sourceFile);
                job.getFiles().add(fileState);
                job.setCurrentFileName(sourceFile.getFileName().toString());
                try {
                    processSingleFile(job, sourceDirectory, outputDirectory, sourceFile, fileState);
                } catch (BatchJobCancelledException e) {
                    fileState.setStatus(BatchJobItemStatus.CANCELLED);
                    fileState.setErrorMessage(e.getMessage());
                    throw e;
                } catch (Exception e) {
                    if (job.isCancelRequested() || Thread.currentThread().isInterrupted()) {
                        fileState.setStatus(BatchJobItemStatus.CANCELLED);
                        fileState.setErrorMessage("Обработка файла отменена");
                        throw new BatchJobCancelledException("Задача была отменена", e);
                    }
                    fileState.setStatus(BatchJobItemStatus.FAILED);
                    fileState.setErrorMessage(rootMessage(e));
                    job.setFailedFiles(job.getFailedFiles() + 1);
                    LOGGER.error("Error while processing file [{}] in job [{}]: {}",
                            sourceFile,
                            job.getId(),
                            e.getMessage(),
                            e);
                    if (job.isStopOnError()) {
                        throw new IllegalStateException("Остановка по первой ошибке: " + rootMessage(e), e);
                    }
                }
                processed++;
                job.setProcessedFiles(processed);
                job.setProgressPercent(processingProgress(processed, job.getTotalFiles()));
                job.setMessage("Обработано файлов: " + processed + " из " + job.getTotalFiles());
                publish(job);
            }

            throwIfCancelled(job);
            packageArtifacts(job, outputDirectory);
            completeJob(job, job.getFailedFiles() > 0
                    ? "Обработка завершена с ошибками. Ошибок: " + job.getFailedFiles()
                    : "Обработка успешно завершена");
        } catch (BatchJobCancelledException e) {
            cancelJob(job, e.getMessage());
        } catch (Exception e) {
            if (job.isCancelRequested() || Thread.currentThread().isInterrupted()) {
                cancelJob(job, "Задача была отменена");
            } else {
                failJob(job, e);
            }
        }
    }

    private void processSingleFile(BatchJobState job,
                                   Path sourceDirectory,
                                   Path outputDirectory,
                                   Path sourceFile,
                                   BatchJobFileState fileState) throws IOException {
        Path targetDirectory = resolveTargetDirectory(outputDirectory, sourceDirectory, sourceFile);
        Files.createDirectories(targetDirectory);

        String overviewBaseName = fileNameFactory.overviewBaseName(sourceFile);
        String translationBaseName = fileNameFactory.translationBaseName(sourceFile);

        Path existingOverviewFile = findExistingGeneratedFile(targetDirectory, overviewBaseName);
        Path existingTranslationFile = findExistingGeneratedFile(targetDirectory, translationBaseName);
        if (!job.isOverwriteExisting() && (existingOverviewFile != null || existingTranslationFile != null)) {
            if (existingOverviewFile != null) {
                attachArtifact(job, outputDirectory, existingOverviewFile, ArtifactType.OVERVIEW_TEXT, fileState, true);
            }
            if (existingTranslationFile != null) {
                attachArtifact(job, outputDirectory, existingTranslationFile, ArtifactType.TRANSLATION_TEXT, fileState, false);
            }
            fileState.setStatus(BatchJobItemStatus.SKIPPED);
            fileState.setErrorMessage("Результаты уже существуют, overwriteExisting=false");
            return;
        }

        if (job.isOverwriteExisting()) {
            deleteExistingGeneratedFiles(targetDirectory, overviewBaseName);
            deleteExistingGeneratedFiles(targetDirectory, translationBaseName);
        }

        throwIfCancelled(job);
        updateStage(job, BatchJobStage.TRANSCRIBING, "Отправляю файл в faster-whisper: " + sourceFile.getFileName());
        String whisperTaskId = UUID.randomUUID().toString();
        job.setCurrentWhisperTaskId(whisperTaskId);
        WhisperTranscriptionResult transcriptionResult;
        try {
            transcriptionResult = executeWithHeartbeat(job,
                    () -> whisperBackendClient.transcribe(
                            sourceFile,
                            job.getWhisperModelSize(),
                            job.getWhisperInputMode(),
                            job.getClientId(),
                            whisperTaskId
                    ));
        } finally {
            job.setCurrentWhisperTaskId(null);
        }
        fileState.setTranscriptionFilePath(transcriptionResult.getTranscriptionFilePath());

        String transcriptionText = normalizeText(transcriptionResult.getTranscriptionText());
        if (!StringUtils.hasText(transcriptionText)) {
            throw new IllegalStateException("Whisper вернул пустую транскрибацию");
        }
        String llmInput = prepareLlmInput(transcriptionText);

        int interestScore;
        boolean keywordOverride = false;
        String matchedKeyword = null;
        KeywordOverrideService.KeywordMatch preScoreKeywordMatch = keywordOverrideService.findFirstMatch(transcriptionText, llmInput)
                .orElse(null);
        if (preScoreKeywordMatch != null) {
            interestScore = 100;
            keywordOverride = true;
            matchedKeyword = preScoreKeywordMatch.getKeyword();
            updateStage(job,
                    BatchJobStage.SCORING_INTEREST,
                    "Ключевое слово найдено в транскрибации, интересность = 100/100: " + sourceFile.getFileName());
            publish(job);
        } else {
            throwIfCancelled(job);
            updateStage(job, BatchJobStage.SCORING_INTEREST, "Оцениваю интересность разговора: " + sourceFile.getFileName());
            interestScore = executeWithHeartbeat(job,
                    () -> ollamaClient.score(job.getLlmModelPreset(), job.getInterestingnessPrompt(), llmInput));
        }

        throwIfCancelled(job);
        updateStage(job, BatchJobStage.GENERATING_OVERVIEW, "Генерирую обзор тем разговора: " + sourceFile.getFileName());
        String overview = executeWithHeartbeat(job,
                () -> normalizeText(ollamaClient.summarize(job.getLlmModelPreset(), job.getSummaryPrompt(), llmInput)));

        throwIfCancelled(job);
        updateStage(job, BatchJobStage.TRANSLATING_TO_RUSSIAN, "Перевожу разговор на русский: " + sourceFile.getFileName());
        String translation = executeWithHeartbeat(job,
                () -> normalizeText(ollamaClient.translate(job.getLlmModelPreset(), job.getTranslationPrompt(), llmInput)));

        KeywordOverrideService.KeywordMatch postScoreKeywordMatch = keywordOverrideService.findFirstMatch(overview, translation).orElse(null);
        if (postScoreKeywordMatch != null) {
            interestScore = 100;
            keywordOverride = true;
            if (!StringUtils.hasText(matchedKeyword)) {
                matchedKeyword = postScoreKeywordMatch.getKeyword();
            }
        }

        fileState.setInterestingnessScore(interestScore);
        fileState.setKeywordMatchOverride(keywordOverride);
        fileState.setMatchedKeyword(matchedKeyword);

        Path overviewFile = targetDirectory.resolve(fileNameFactory.overviewFileName(sourceFile, interestScore));
        Path translationFile = targetDirectory.resolve(fileNameFactory.translationFileName(sourceFile, interestScore));

        throwIfCancelled(job);
        updateStage(job, BatchJobStage.WRITING_FILES, "Пишу итоговые txt-файлы: " + sourceFile.getFileName());
        writeTextFile(
                overviewFile,
                buildOverviewContent(interestScore, overview, transcriptionText.length(), llmInput.length(), keywordOverride, matchedKeyword),
                job.isOverwriteExisting()
        );
        writeTextFile(translationFile, translation + System.lineSeparator(), job.isOverwriteExisting());

        attachArtifact(job, outputDirectory, overviewFile, ArtifactType.OVERVIEW_TEXT, fileState, true);
        attachArtifact(job, outputDirectory, translationFile, ArtifactType.TRANSLATION_TEXT, fileState, false);
        fileState.setStatus(BatchJobItemStatus.SUCCESS);
    }

    private void packageArtifacts(BatchJobState job, Path outputDirectory) throws IOException {
        job.setCurrentFileName(null);
        job.setStage(BatchJobStage.PACKAGING_RESULTS);
        job.setProgressPercent(95);
        job.setMessage("Формирую итоговые артефакты");
        publish(job);

        throwIfCancelled(job);
        if (properties.getProcessing().isIncludeManifest()) {
            Path manifestFile = outputDirectory.resolve(fileNameFactory.manifestFileName());
            writeManifest(job, manifestFile);
            registerArtifact(job, ArtifactType.MANIFEST_JSON, outputDirectory, manifestFile);
        }

        throwIfCancelled(job);
        if (properties.getProcessing().isIncludeZipArchive()) {
            Path zipFile = outputDirectory.resolve(fileNameFactory.zipFileName(job.getId()));
            zipArchiveBuilder.build(outputDirectory, zipFile);
            registerArtifact(job, ArtifactType.ZIP_ARCHIVE, outputDirectory, zipFile);
        }
    }

    private void writeManifest(BatchJobState job, Path manifestFile) throws IOException {
        Files.createDirectories(manifestFile.getParent());
        BatchJobResponse response = responseMapper.toDetailResponse(job);
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(manifestFile.toFile(), response);
    }

    private BatchJobArtifactState registerArtifact(BatchJobState job,
                                                   ArtifactType type,
                                                   Path outputDirectory,
                                                   Path absolutePath) throws IOException {
        for (BatchJobArtifactState existing : job.getArtifacts()) {
            if (absolutePath.toAbsolutePath().normalize().equals(existing.getAbsolutePath())) {
                existing.setSizeBytes(Files.size(absolutePath));
                return existing;
            }
        }
        BatchJobArtifactState artifact = new BatchJobArtifactState();
        artifact.setId(UUID.randomUUID().toString());
        artifact.setType(type);
        artifact.setAbsolutePath(absolutePath.toAbsolutePath().normalize());
        artifact.setFileName(absolutePath.getFileName().toString());
        artifact.setRelativePath(outputDirectory.relativize(absolutePath).toString().replace('\\', '/'));
        artifact.setSizeBytes(Files.size(absolutePath));
        job.getArtifacts().add(artifact);
        return artifact;
    }

    private void attachArtifact(BatchJobState job,
                                Path outputDirectory,
                                Path file,
                                ArtifactType type,
                                BatchJobFileState fileState,
                                boolean overview) throws IOException {
        BatchJobArtifactState artifact = registerArtifact(job, type, outputDirectory, file);
        if (overview) {
            fileState.setOverviewArtifactId(artifact.getId());
            fileState.setOverviewFileName(artifact.getFileName());
        } else {
            fileState.setTranslationArtifactId(artifact.getId());
            fileState.setTranslationFileName(artifact.getFileName());
        }
    }

    private BatchJobFileState createFileState(Path sourceDirectory, Path sourceFile) {
        BatchJobFileState state = new BatchJobFileState();
        state.setSourceFileName(sourceFile.getFileName().toString());
        state.setSourceRelativePath(sourceDirectory.relativize(sourceFile).toString().replace('\\', '/'));
        return state;
    }

    private List<Path> scanInputFiles(Path sourceDirectory, boolean recursive) throws IOException {
        Set<String> allowedExtensions = new HashSet<>();
        for (String extension : properties.getProcessing().getAllowedExtensions()) {
            allowedExtensions.add(extension.toLowerCase(Locale.ROOT));
        }

        List<Path> files = new ArrayList<>();
        if (recursive) {
            Files.walkFileTree(sourceDirectory, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (!dir.equals(sourceDirectory)
                            && dir.getFileName() != null
                            && properties.getProcessing().getOutputDirectoryName().equalsIgnoreCase(dir.getFileName().toString())) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (attrs.isRegularFile() && isAllowedExtension(file, allowedExtensions)) {
                        files.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } else {
            try (var stream = Files.list(sourceDirectory)) {
                stream.filter(Files::isRegularFile)
                        .filter(file -> isAllowedExtension(file, allowedExtensions))
                        .forEach(files::add);
            }
        }

        files.sort(Comparator.naturalOrder());
        if (files.size() > properties.getProcessing().getMaxFilesPerJob()) {
            throw new IllegalArgumentException("Найдено слишком много файлов для одной задачи: "
                    + files.size() + ", лимит: " + properties.getProcessing().getMaxFilesPerJob());
        }
        return files;
    }

    private boolean isAllowedExtension(Path file, Set<String> allowedExtensions) {
        String name = file.getFileName().toString();
        int dotIndex = name.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == name.length() - 1) {
            return false;
        }
        String extension = name.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        return allowedExtensions.contains(extension);
    }

    private Path resolveOutputDirectory(Path sourceDirectory, BatchJobState job) {
        Path root = sourceDirectory.resolve(properties.getProcessing().getOutputDirectoryName());
        return properties.getProcessing().isUseJobSubdirectory()
                ? root.resolve(job.getId())
                : root;
    }

    private Path resolveTargetDirectory(Path outputDirectory, Path sourceDirectory, Path sourceFile) {
        Path relativePath = sourceDirectory.relativize(sourceFile);
        Path parent = relativePath.getParent();
        return parent == null ? outputDirectory : outputDirectory.resolve(parent);
    }

    private int processingProgress(int processed, int total) {
        if (total <= 0) {
            return 90;
        }
        int result = 5 + (int) Math.floor(((double) processed / (double) total) * 85.0d);
        return Math.min(result, 90);
    }

    private void completeJob(BatchJobState job, String message) {
        job.setFinishedAt(Instant.now());
        job.setCurrentFileName(null);
        job.setCurrentWhisperTaskId(null);
        job.setStage(BatchJobStage.COMPLETED);
        job.setStatus(job.getFailedFiles() > 0 ? BatchJobStatus.COMPLETED_WITH_ERRORS : BatchJobStatus.COMPLETED);
        job.setProgressPercent(100);
        job.setMessage(message);
        publish(job);
    }

    private void cancelJob(BatchJobState job, String message) {
        job.setFinishedAt(Instant.now());
        job.setCurrentFileName(null);
        job.setCurrentWhisperTaskId(null);
        job.setStage(BatchJobStage.CANCELLED);
        job.setStatus(BatchJobStatus.CANCELLED);
        job.setMessage(StringUtils.hasText(message) ? message : "Задача отменена");
        publish(job);
    }

    private void failJob(BatchJobState job, Exception e) {
        job.setFinishedAt(Instant.now());
        job.setCurrentWhisperTaskId(null);
        job.setStage(BatchJobStage.FAILED);
        job.setStatus(BatchJobStatus.FAILED);
        job.setMessage(rootMessage(e));
        publish(job);
    }

    private void updateStage(BatchJobState job, BatchJobStage stage, String message) {
        if (job.isCancelRequested()) {
            throw new BatchJobCancelledException("Задача была отменена");
        }
        job.setStage(stage);
        job.setMessage(message);
        publish(job);
    }

    private String buildOverviewContent(int interestScore,
                                        String overview,
                                        int originalChars,
                                        int llmChars,
                                        boolean keywordOverride,
                                        String matchedKeyword) {
        String text = StringUtils.hasText(overview) ? overview.strip() : "";
        StringBuilder builder = new StringBuilder();
        builder.append("Интересность разговора: ").append(interestScore).append("/100").append(System.lineSeparator());
        if (keywordOverride) {
            builder.append("Ключевое слово / фраза: ")
                    .append(StringUtils.hasText(matchedKeyword) ? matchedKeyword : "matched")
                    .append(" -> score принудительно установлен в 100/100")
                    .append(System.lineSeparator());
        }
        builder.append("Длина транскрибации: ").append(originalChars).append(" символов").append(System.lineSeparator());
        if (llmChars < originalChars) {
            builder.append("В LLM был отправлен усечённый текст: ").append(llmChars).append(" символов").append(System.lineSeparator());
        }
        builder.append(System.lineSeparator()).append(text).append(System.lineSeparator());
        return builder.toString();
    }

    private void writeTextFile(Path file, String content, boolean overwrite) throws IOException {
        Files.createDirectories(file.getParent());
        if (overwrite) {
            Files.writeString(
                    file,
                    content,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            );
        } else if (!Files.exists(file)) {
            Files.writeString(file, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        }
    }

    private String normalizeText(String text) {
        return text == null ? "" : text.strip();
    }

    private String prepareLlmInput(String transcriptionText) {
        int max = properties.getProcessing().getLlmMaxInputCharacters();
        if (max <= 0 || transcriptionText.length() <= max) {
            return transcriptionText;
        }
        return transcriptionText.substring(0, max) + System.lineSeparator()
                + System.lineSeparator()
                + "[TRUNCATED_FOR_LLM " + transcriptionText.length() + "->" + max + "]";
    }

    private void throwIfCancelled(BatchJobState job) {
        if (job.isCancelRequested() || Thread.currentThread().isInterrupted()) {
            throw new BatchJobCancelledException("Задача была отменена");
        }
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return StringUtils.hasText(current.getMessage()) ? current.getMessage() : throwable.getClass().getSimpleName();
    }

    private void publish(BatchJobState job) {
        progressNotifier.notifyJobUpdated(responseMapper.toSummaryResponse(job));
    }

    private Path findExistingGeneratedFile(Path targetDirectory, String baseName) throws IOException {
        if (targetDirectory == null || !Files.isDirectory(targetDirectory)) {
            return null;
        }
        try (var stream = Files.list(targetDirectory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> matchesGeneratedFileName(path.getFileName().toString(), baseName))
                    .sorted(Comparator.comparing((Path path) -> path.getFileName().toString()).reversed())
                    .findFirst()
                    .orElse(null);
        }
    }

    private void deleteExistingGeneratedFiles(Path targetDirectory, String baseName) throws IOException {
        if (targetDirectory == null || !Files.isDirectory(targetDirectory)) {
            return;
        }
        try (var stream = Files.list(targetDirectory)) {
            for (Path path : stream
                    .filter(Files::isRegularFile)
                    .filter(item -> matchesGeneratedFileName(item.getFileName().toString(), baseName))
                    .toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private boolean matchesGeneratedFileName(String candidateName, String baseName) {
        return candidateName.equals(baseName) || candidateName.endsWith("_" + baseName);
    }

    private <T> T executeWithHeartbeat(BatchJobState job, CheckedSupplier<T> supplier) {
        int intervalSeconds = Math.max(0, properties.getProcessing().getExternalStageHeartbeatSeconds());
        if (intervalSeconds <= 0) {
            try {
                return supplier.get();
            } catch (RuntimeException runtimeException) {
                throw runtimeException;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("batch-stage-heartbeat-" + job.getId());
            thread.setDaemon(true);
            return thread;
        });
        ScheduledFuture<?> heartbeat = scheduler.scheduleAtFixedRate(() -> {
            try {
                if (!job.isCancelRequested()) {
                    publish(job);
                }
            } catch (Exception ignored) {
                // best effort heartbeat for UI only
            }
        }, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
        try {
            return supplier.get();
        } catch (RuntimeException runtimeException) {
            throw runtimeException;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            heartbeat.cancel(true);
            scheduler.shutdownNow();
        }
    }

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws Exception;
    }
}
