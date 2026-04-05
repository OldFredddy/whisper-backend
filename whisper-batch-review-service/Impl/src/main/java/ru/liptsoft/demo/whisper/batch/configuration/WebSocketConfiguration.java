package ru.liptsoft.demo.whisper.batch.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import ru.liptsoft.demo.whisper.batch.websocket.ProgressWebSocketHandler;

import static ru.liptsoft.demo.whisper.batch.EndpointConstants.WEBSOCKET_PROGRESS_PATH;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfiguration implements WebSocketConfigurer {
    private final ProgressWebSocketHandler progressWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(progressWebSocketHandler, WEBSOCKET_PROGRESS_PATH)
                .setAllowedOriginPatterns("*");
    }
}
