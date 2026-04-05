package org.oldfr.whisper.faster.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.oldfr.whisper.faster.EndpointConstants;
import org.oldfr.whisper.faster.model.WhisperServiceSnapshotResponse;
import org.oldfr.whisper.faster.model.WhisperTaskResponse;
import org.oldfr.whisper.faster.service.WhisperAdministrationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(EndpointConstants.INTERNAL_API_ROOT_HTTP)
public class WhisperAdministrationController {
    private final WhisperAdministrationService whisperAdministrationService;

    @Operation(summary = "Get whisper backend internal snapshot")
    @GetMapping("/snapshot")
    public WhisperServiceSnapshotResponse snapshot() {
        return whisperAdministrationService.snapshot();
    }

    @Operation(summary = "Get all tracked whisper tasks")
    @GetMapping("/tasks")
    public List<WhisperTaskResponse> getTasks() {
        return whisperAdministrationService.getTasks();
    }

    @Operation(summary = "Get whisper task by id")
    @GetMapping("/tasks/{taskId}")
    public WhisperTaskResponse getTask(@PathVariable String taskId) {
        return whisperAdministrationService.getTask(taskId);
    }

    @Operation(summary = "Request whisper task cancellation")
    @PostMapping("/tasks/{taskId}/cancel")
    public WhisperTaskResponse cancel(@PathVariable String taskId) {
        return whisperAdministrationService.cancel(taskId);
    }
}
