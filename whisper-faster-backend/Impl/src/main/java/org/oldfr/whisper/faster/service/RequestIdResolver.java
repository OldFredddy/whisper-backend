package org.oldfr.whisper.faster.service;

import jakarta.servlet.http.HttpServletRequest;
import org.oldfr.whisper.faster.configuration.WhisperApplicationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Component
public class RequestIdResolver {
    private final WhisperApplicationProperties properties;

    public RequestIdResolver(WhisperApplicationProperties properties) {
        this.properties = properties;
    }

    public String resolve(HttpServletRequest request) {
        String headerName = properties.getRequestIdHeaderName();
        if (StringUtils.hasText(headerName)) {
            String value = request.getHeader(headerName);
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return UUID.randomUUID().toString();
    }
}
