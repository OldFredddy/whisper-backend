package ru.liptsoft.demo.whisper.batch.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import ru.liptsoft.demo.whisper.batch.model.BatchJobResponse;

@Component
public class ProgressNotifier {
    private final ObjectMapper objectMapper;
    private final ProgressWebSocketHandler progressWebSocketHandler;

    public ProgressNotifier(ObjectMapper objectMapper,
                            ProgressWebSocketHandler progressWebSocketHandler) {
        this.objectMapper = objectMapper;
        this.progressWebSocketHandler = progressWebSocketHandler;
    }

    public void notifyJobUpdated(BatchJobResponse jobSummary) {
        try {
            ProgressPayload payload = new ProgressPayload("JOB_UPDATED", jobSummary.getClientId(), jobSummary);
            progressWebSocketHandler.broadcast(objectMapper.writeValueAsString(payload));
        } catch (Exception ignored) {
            // UI push is best-effort, REST endpoints still reflect actual state.
        }
    }
}
