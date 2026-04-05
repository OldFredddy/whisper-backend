package ru.liptsoft.demo.whisper.batch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BatchJobCreatedResponse {
    private String jobId;
    private String clientId;
    private BatchJobStatus status;
    private BatchJobStage stage;
}
