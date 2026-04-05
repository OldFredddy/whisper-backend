package ru.liptsoft.demo.whisper.batch.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.liptsoft.demo.whisper.batch.internal.BatchServiceSnapshotResponse;
import ru.liptsoft.demo.whisper.batch.internal.SystemLoadSnapshot;
import ru.liptsoft.demo.whisper.batch.model.BatchJobState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobStatus;
import ru.liptsoft.demo.whisper.batch.store.InMemoryBatchJobStore;
import ru.liptsoft.demo.whisper.batch.websocket.ProgressWebSocketHandler;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;

@Service
public class BatchServiceSnapshotService {
    private final InMemoryBatchJobStore store;
    private final BatchJobResponseMapper responseMapper;
    private final ProgressWebSocketHandler progressWebSocketHandler;
    private final ThreadPoolExecutor batchJobExecutor;
    private final SystemLoadService systemLoadService;
    private final long startedAtMillis = System.currentTimeMillis();

    public BatchServiceSnapshotService(InMemoryBatchJobStore store,
                                      BatchJobResponseMapper responseMapper,
                                      ProgressWebSocketHandler progressWebSocketHandler,
                                      @Qualifier("batchJobExecutor") ThreadPoolExecutor batchJobExecutor,
                                      SystemLoadService systemLoadService) {
        this.store = store;
        this.responseMapper = responseMapper;
        this.progressWebSocketHandler = progressWebSocketHandler;
        this.batchJobExecutor = batchJobExecutor;
        this.systemLoadService = systemLoadService;
    }

    public BatchServiceSnapshotResponse snapshot() {
        List<BatchJobState> jobs = store.findAll();
        SystemLoadSnapshot systemLoadSnapshot = systemLoadService.snapshot();

        BatchServiceSnapshotResponse response = new BatchServiceSnapshotResponse();
        response.setServiceName("whisper-batch-review-service");
        response.setTimestamp(Instant.now());
        response.setUptimeMillis(System.currentTimeMillis() - startedAtMillis);
        response.setTotalJobs(jobs.size());
        response.setQueuedJobs(count(jobs, BatchJobStatus.QUEUED));
        response.setRunningJobs(count(jobs, BatchJobStatus.RUNNING));
        response.setCancelRequestedJobs(count(jobs, BatchJobStatus.CANCEL_REQUESTED));
        response.setCompletedJobs(count(jobs, BatchJobStatus.COMPLETED));
        response.setCompletedWithErrorsJobs(count(jobs, BatchJobStatus.COMPLETED_WITH_ERRORS));
        response.setFailedJobs(count(jobs, BatchJobStatus.FAILED));
        response.setCancelledJobs(count(jobs, BatchJobStatus.CANCELLED));
        response.setTotalProcessedFiles(jobs.stream().mapToLong(BatchJobState::getProcessedFiles).sum());
        response.setTotalFailedFiles(jobs.stream().mapToLong(BatchJobState::getFailedFiles).sum());
        response.setTotalKnownClients(store.getKnownClientIds().size());
        response.setClientIds(store.getKnownClientIds());
        response.setActiveWebSocketSessions(progressWebSocketHandler.activeSessions());
        response.setActiveWebSocketClients(progressWebSocketHandler.activeClients());
        response.setExecutorActiveCount(batchJobExecutor.getActiveCount());
        response.setExecutorQueueSize(batchJobExecutor.getQueue().size());
        response.setExecutorPoolSize(batchJobExecutor.getPoolSize());
        response.setProcessCpuLoadPercent(systemLoadSnapshot.getProcessCpuLoadPercent());
        response.setSystemCpuLoadPercent(systemLoadSnapshot.getSystemCpuLoadPercent());
        response.setHeapUsedBytes(systemLoadSnapshot.getHeapUsedBytes());
        response.setHeapCommittedBytes(systemLoadSnapshot.getHeapCommittedBytes());
        response.setHeapMaxBytes(systemLoadSnapshot.getHeapMaxBytes());
        response.setJobs(jobs.stream().map(responseMapper::toSummaryResponse).toList());
        return response;
    }

    private int count(List<BatchJobState> jobs, BatchJobStatus status) {
        return (int) jobs.stream().filter(item -> item.getStatus() == status).count();
    }
}
