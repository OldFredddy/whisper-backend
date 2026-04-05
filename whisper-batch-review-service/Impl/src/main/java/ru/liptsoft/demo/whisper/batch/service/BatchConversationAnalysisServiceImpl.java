package ru.liptsoft.demo.whisper.batch.service;

import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import ru.liptsoft.demo.whisper.batch.BatchConversationAnalysisService;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;
import ru.liptsoft.demo.whisper.batch.model.BatchJobCreateRequest;
import ru.liptsoft.demo.whisper.batch.model.BatchJobCreatedResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobStage;
import ru.liptsoft.demo.whisper.batch.model.BatchJobState;
import ru.liptsoft.demo.whisper.batch.model.ClientInfoResponse;
import ru.liptsoft.demo.whisper.batch.store.InMemoryBatchJobStore;
import ru.liptsoft.demo.whisper.batch.util.ClientIdResolver;
import ru.liptsoft.demo.whisper.batch.util.DirectoryPathNormalizer;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BatchConversationAnalysisServiceImpl implements BatchConversationAnalysisService {
    private final InMemoryBatchJobStore store;
    private final BatchJobProcessor batchJobProcessor;
    private final BatchConversationAnalysisProperties properties;
    private final ClientIdResolver clientIdResolver;
    private final BatchJobResponseMapper responseMapper;
    private final BatchJobCancellationService batchJobCancellationService;
    private final DirectoryPathNormalizer directoryPathNormalizer;

    public BatchConversationAnalysisServiceImpl(InMemoryBatchJobStore store,
                                               BatchJobProcessor batchJobProcessor,
                                               BatchConversationAnalysisProperties properties,
                                               ClientIdResolver clientIdResolver,
                                               BatchJobResponseMapper responseMapper,
                                               BatchJobCancellationService batchJobCancellationService,
                                               DirectoryPathNormalizer directoryPathNormalizer) {
        this.store = store;
        this.batchJobProcessor = batchJobProcessor;
        this.properties = properties;
        this.clientIdResolver = clientIdResolver;
        this.responseMapper = responseMapper;
        this.batchJobCancellationService = batchJobCancellationService;
        this.directoryPathNormalizer = directoryPathNormalizer;
    }

    @Override
    public BatchJobCreatedResponse create(BatchJobCreateRequest request) {
        Assert.notNull(request, "request cannot be null");
        Path directoryPath = normalizeDirectory(request.getDirectoryPath());
        if (!Files.isDirectory(directoryPath) || !Files.isReadable(directoryPath)) {
            throw new IllegalArgumentException("Каталог не найден или недоступен: " + directoryPath);
        }

        String clientId = clientIdResolver.resolveCurrentClientId();
        BatchJobState job = new BatchJobState();
        job.setId(UUID.randomUUID().toString());
        job.setClientId(clientId);
        job.setDirectoryPath(directoryPath.toString());
        job.setWhisperModelSize(request.getWhisperModelSize());
        job.setLlmModelPreset(request.getLlmModelPreset());
        job.setWhisperInputMode(Optional.ofNullable(request.getWhisperInputMode())
                .orElse(properties.getWhisper().getInputMode()));
        job.setRecursive(Optional.ofNullable(request.getRecursive())
                .orElse(properties.getProcessing().isRecursiveByDefault()));
        job.setOverwriteExisting(Optional.ofNullable(request.getOverwriteExisting())
                .orElse(properties.getProcessing().isOverwriteExistingByDefault()));
        job.setStopOnError(Optional.ofNullable(request.getStopOnError())
                .orElse(properties.getProcessing().isStopOnErrorByDefault()));
        job.setInterestingnessPrompt(resolvePrompt(request.getInterestingnessPrompt(), properties.getPrompts().getInterestingness()));
        job.setSummaryPrompt(resolvePrompt(request.getSummaryPrompt(), properties.getPrompts().getSummary()));
        job.setTranslationPrompt(resolvePrompt(request.getTranslationPrompt(), properties.getPrompts().getTranslation()));
        job.setStage(BatchJobStage.QUEUED);
        job.setMessage("Задача поставлена в очередь");

        batchJobProcessor.submit(job);
        return new BatchJobCreatedResponse(job.getId(), clientId, job.getStatus(), job.getStage());
    }

    @Override
    public BatchJobResponse getById(String jobId) {
        String clientId = clientIdResolver.resolveCurrentClientId();
        return responseMapper.toDetailResponse(store.requireOwnedBy(clientId, jobId));
    }

    @Override
    public List<BatchJobResponse> getMine() {
        String clientId = clientIdResolver.resolveCurrentClientId();
        return store.findByClientId(clientId).stream()
                .map(responseMapper::toSummaryResponse)
                .toList();
    }

    @Override
    public BatchJobResponse cancel(String jobId) {
        Assert.hasText(jobId, "jobId cannot be blank");
        return batchJobCancellationService.cancelMine(jobId);
    }

    @Override
    public ClientInfoResponse getCurrentClientInfo() {
        String clientId = clientIdResolver.resolveCurrentClientId();
        return new ClientInfoResponse(clientId, clientId);
    }

    private Path normalizeDirectory(String rawDirectory) {
        Assert.hasText(rawDirectory, "directoryPath cannot be blank");
        String normalizedInput = directoryPathNormalizer.normalizeRawInput(rawDirectory);
        try {
            return Path.of(normalizedInput).toAbsolutePath().normalize();
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("Некорректный path каталога: " + rawDirectory, e);
        }
    }

    private String resolvePrompt(String requestPrompt, String defaultPrompt) {
        return StringUtils.hasText(requestPrompt) ? requestPrompt.trim() : defaultPrompt;
    }
}
