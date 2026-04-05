package ru.liptsoft.demo.whisper.batch.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProgressPayload {
    private String type;
    private String clientId;
    private BatchJobResponse job;
}
