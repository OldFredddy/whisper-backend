package ru.liptsoft.demo.whisper.batch.service;

import org.springframework.stereotype.Service;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobStage;
import ru.liptsoft.demo.whisper.batch.model.BatchJobState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobStatus;
import ru.liptsoft.demo.whisper.batch.store.InMemoryBatchJobStore;
import ru.liptsoft.demo.whisper.batch.util.ClientIdResolver;
import ru.liptsoft.demo.whisper.batch.websocket.ProgressNotifier;

import java.time.Instant;

@Service
public class BatchJobCancellationService {
    private final InMemoryBatchJobStore store;
    private final ClientIdResolver clientIdResolver;
    private final BatchJobExecutionRegistry executionRegistry;
    private final BatchJobResponseMapper responseMapper;
    private final ProgressNotifier progressNotifier;
    private final WhisperBackendControlClient whisperBackendControlClient;

    public BatchJobCancellationService(InMemoryBatchJobStore store,
                                       ClientIdResolver clientIdResolver,
                                       BatchJobExecutionRegistry executionRegistry,
                                       BatchJobResponseMapper responseMapper,
                                       ProgressNotifier progressNotifier,
                                       WhisperBackendControlClient whisperBackendControlClient) {
        this.store = store;
        this.clientIdResolver = clientIdResolver;
        this.executionRegistry = executionRegistry;
        this.responseMapper = responseMapper;
        this.progressNotifier = progressNotifier;
        this.whisperBackendControlClient = whisperBackendControlClient;
    }

    public BatchJobResponse cancelMine(String jobId) {
        String clientId = clientIdResolver.resolveCurrentClientId();
        BatchJobState job = store.requireOwnedBy(clientId, jobId);
        return cancel(job);
    }

    public BatchJobResponse cancelAny(String jobId) {
        BatchJobState job = store.requireById(jobId);
        return cancel(job);
    }

    private BatchJobResponse cancel(BatchJobState job) {
        if (job.getStatus() == BatchJobStatus.COMPLETED
                || job.getStatus() == BatchJobStatus.COMPLETED_WITH_ERRORS
                || job.getStatus() == BatchJobStatus.FAILED
                || job.getStatus() == BatchJobStatus.CANCELLED) {
            return responseMapper.toDetailResponse(job);
        }
        job.setCancelRequested(true);
        if (job.getCancelRequestedAt() == null) {
            job.setCancelRequestedAt(Instant.now());
        }
        if (job.getStatus() == BatchJobStatus.QUEUED || job.getStatus() == BatchJobStatus.RUNNING) {
            job.setStatus(BatchJobStatus.CANCEL_REQUESTED);
        }
        job.setStage(BatchJobStage.CANCELLING);
        job.setMessage("Запрошена отмена задачи");

        whisperBackendControlClient.cancelTaskIfPossible(job.getCurrentWhisperTaskId(), job.getClientId());
        boolean cancelledFuture = executionRegistry.cancel(job.getId());
        if (job.getStatus() == BatchJobStatus.CANCEL_REQUESTED && job.getStartedAt() == null) {
            job.setStatus(BatchJobStatus.CANCELLED);
            job.setStage(BatchJobStage.CANCELLED);
            job.setFinishedAt(Instant.now());
            job.setMessage(cancelledFuture ? "Задача отменена до старта" : "Задача помечена как отменённая");
            executionRegistry.unregister(job.getId());
        }

        progressNotifier.notifyJobUpdated(responseMapper.toSummaryResponse(job));
        return responseMapper.toDetailResponse(job);
    }
}
