package ru.liptsoft.demo.whisper.batch.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WhisperTranscriptionResult {
    private String rawResponse;
    private String transcriptionText;
    private String transcriptionFilePath;
}
