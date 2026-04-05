package ru.liptsoft.demo.whisper.batch;

import ru.liptsoft.demo.whisper.batch.model.BatchJobCreateRequest;
import ru.liptsoft.demo.whisper.batch.model.BatchJobCreatedResponse;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;
import ru.liptsoft.demo.whisper.batch.model.ClientInfoResponse;

import java.util.List;

/**
 * Public API of whisper batch review service.
 */
public interface BatchConversationAnalysisService {
    /**
     * Create a new batch job.
     *
     * @param request Parameters for batch job creation.
     * @throws IllegalArgumentException in case of {@code null} request.
     * @return Created job descriptor.
     */
    BatchJobCreatedResponse create(BatchJobCreateRequest request);

    /**
     * Get job by id for the current client.
     *
     * @param jobId Job id.
     * @throws IllegalArgumentException in case of blank id.
     * @return Job state.
     */
    BatchJobResponse getById(String jobId);

    /**
     * Get all jobs for the current client.
     *
     * @return Jobs of the current client.
     */
    List<BatchJobResponse> getMine();

    /**
     * Cancel job for the current client.
     *
     * @param jobId Job id.
     * @throws IllegalArgumentException in case of blank id.
     * @return Updated job state.
     */
    BatchJobResponse cancel(String jobId);

    /**
     * Resolve current client info.
     *
     * @return Client info.
     */
    ClientInfoResponse getCurrentClientInfo();
}
