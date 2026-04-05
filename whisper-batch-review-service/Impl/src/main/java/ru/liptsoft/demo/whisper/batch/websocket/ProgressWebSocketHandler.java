package ru.liptsoft.demo.whisper.batch.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import ru.liptsoft.demo.whisper.batch.util.ClientIdResolver;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ProgressWebSocketHandler extends TextWebSocketHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProgressWebSocketHandler.class);
    private static final int SEND_TIME_LIMIT_MS = 10_000;
    private static final int BUFFER_SIZE_LIMIT_BYTES = 512 * 1024;

    private final ClientIdResolver clientIdResolver;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, WebSocketSession> sessionsById = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> clientIdsBySessionId = new ConcurrentHashMap<>();

    public ProgressWebSocketHandler(ClientIdResolver clientIdResolver, ObjectMapper objectMapper) {
        this.clientIdResolver = clientIdResolver;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String clientId = clientIdResolver.resolve(session);
        WebSocketSession decorated = new ConcurrentWebSocketSessionDecorator(
                session,
                SEND_TIME_LIMIT_MS,
                BUFFER_SIZE_LIMIT_BYTES
        );
        sessionsById.put(session.getId(), decorated);
        clientIdsBySessionId.put(session.getId(), clientId);
        ProgressPayload payload = new ProgressPayload("CONNECTED", clientId, null);
        decorated.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        unregister(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        LOGGER.warn("WebSocket error for session {}: {}", session.getId(), exception.getMessage());
        unregister(session);
    }

    public void broadcast(String payload) {
        sessionsById.values().removeIf(session -> !session.isOpen());
        sessionsById.forEach((sessionId, session) -> {
            try {
                session.sendMessage(new TextMessage(payload));
            } catch (IOException e) {
                LOGGER.warn("Unable to push WebSocket update to session {}: {}", sessionId, e.getMessage());
                unregister(session);
            }
        });
    }

    public int activeSessions() {
        return sessionsById.size();
    }

    public int activeClients() {
        return (int) clientIdsBySessionId.values().stream().distinct().count();
    }

    private void unregister(WebSocketSession session) {
        if (session == null) {
            return;
        }
        sessionsById.remove(session.getId());
        clientIdsBySessionId.remove(session.getId());
    }
}
