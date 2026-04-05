package ru.liptsoft.demo.observability.dashboard;

import ru.liptsoft.demo.observability.dashboard.model.DashboardActionResponse;
import ru.liptsoft.demo.observability.dashboard.model.DashboardSnapshotResponse;

/**
 * Public API of conversation observability dashboard service.
 */
public interface ConversationObservabilityService {
    /**
     * Get aggregated dashboard snapshot.
     *
     * @return Dashboard snapshot.
     */
    DashboardSnapshotResponse getSnapshot();

    /**
     * Request cancellation of a batch review job in upstream batch service.
     *
     * @param jobId Batch job id.
     * @return Action result.
     */
    DashboardActionResponse cancelBatchJob(String jobId);

    /**
     * Request cancellation of a whisper task in upstream whisper backend.
     *
     * @param taskId Whisper task id.
     * @return Action result.
     */
    DashboardActionResponse cancelWhisperTask(String taskId);
}
