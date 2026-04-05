package ru.liptsoft.demo.observability.dashboard.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.liptsoft.demo.observability.dashboard.ConversationObservabilityService;
import ru.liptsoft.demo.observability.dashboard.model.DashboardActionResponse;
import ru.liptsoft.demo.observability.dashboard.model.DashboardSnapshotResponse;

import static ru.liptsoft.demo.observability.dashboard.EndpointConstants.BATCH_CANCEL_PATH;
import static ru.liptsoft.demo.observability.dashboard.EndpointConstants.SNAPSHOT_PATH;
import static ru.liptsoft.demo.observability.dashboard.EndpointConstants.WHISPER_CANCEL_PATH;

@RestController
@RequiredArgsConstructor
public class ConversationObservabilityController {
    private final ConversationObservabilityService service;

    @Operation(summary = "Get aggregated dashboard snapshot")
    @GetMapping(SNAPSHOT_PATH)
    public DashboardSnapshotResponse snapshot() {
        return service.getSnapshot();
    }

    @Operation(summary = "Cancel batch job in upstream batch service")
    @PostMapping(BATCH_CANCEL_PATH)
    public DashboardActionResponse cancelBatchJob(@PathVariable String jobId) {
        return service.cancelBatchJob(jobId);
    }

    @Operation(summary = "Cancel whisper task in upstream whisper backend")
    @PostMapping(WHISPER_CANCEL_PATH)
    public DashboardActionResponse cancelWhisperTask(@PathVariable String taskId) {
        return service.cancelWhisperTask(taskId);
    }
}
