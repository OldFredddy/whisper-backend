package ru.liptsoft.demo.whisper.batch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class BatchJobCreateRequest {
    @NotBlank
    private String directoryPath;

    @NotNull
    private WhisperModelSize whisperModelSize = WhisperModelSize.MEDIUM;

    @NotNull
    private LlmModelPreset llmModelPreset = LlmModelPreset.OLLAMA;

    private WhisperInputMode whisperInputMode;
    private Boolean recursive;
    private Boolean overwriteExisting;
    private Boolean stopOnError;
    private String interestingnessPrompt;
    private String summaryPrompt;
    private String translationPrompt;
}
