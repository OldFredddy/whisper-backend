package ru.liptsoft.demo.whisper.batch.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.liptsoft.demo.whisper.batch.internal.BatchServiceSnapshotResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;
import ru.liptsoft.demo.whisper.batch.service.BatchJobCancellationService;
import ru.liptsoft.demo.whisper.batch.service.BatchServiceSnapshotService;

import java.util.List;

import static ru.liptsoft.demo.whisper.batch.EndpointConstants.INTERNAL_JOB_CANCEL_PATH;
import static ru.liptsoft.demo.whisper.batch.EndpointConstants.INTERNAL_JOBS_PATH;
import static ru.liptsoft.demo.whisper.batch.EndpointConstants.INTERNAL_SNAPSHOT_PATH;

@RestController
@RequiredArgsConstructor
public class BatchAdministrationController {
    private final BatchServiceSnapshotService batchServiceSnapshotService;
    private final BatchJobCancellationService batchJobCancellationService;

    @GetMapping(INTERNAL_SNAPSHOT_PATH)
    public BatchServiceSnapshotResponse snapshot() {
        return batchServiceSnapshotService.snapshot();
    }

    @GetMapping(INTERNAL_JOBS_PATH)
    public List<BatchJobResponse> jobs() {
        return batchServiceSnapshotService.snapshot().getJobs();
    }

    @PostMapping(INTERNAL_JOB_CANCEL_PATH)
    public BatchJobResponse cancelAny(@PathVariable String jobId) {
        return batchJobCancellationService.cancelAny(jobId);
    }
}
