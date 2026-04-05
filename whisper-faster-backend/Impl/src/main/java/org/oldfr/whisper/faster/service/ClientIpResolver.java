package org.oldfr.whisper.faster.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ClientIpResolver {
    private static final String X_FORWARDED_FOR = "X-Forwarded-For";
    private static final String UNKNOWN = "unknown";

    public String resolve(HttpServletRequest request) {
        String forwardedFor = request.getHeader(X_FORWARDED_FOR);
        if (StringUtils.hasText(forwardedFor)) {
            String value = forwardedFor.split(",")[0].trim();
            if (StringUtils.hasText(value) && !UNKNOWN.equalsIgnoreCase(value)) {
                return normalizeIp(value);
            }
        }
        return normalizeIp(request.getRemoteAddr());
    }

    public String toDirectoryName(String clientIp) {
        return normalizeIp(clientIp).replace('.', '_').replace(':', '_');
    }

    private String normalizeIp(String value) {
        if (!StringUtils.hasText(value)) {
            return UNKNOWN;
        }
        String normalized = value.trim();
        if (normalized.startsWith("::ffff:")) {
            normalized = normalized.substring("::ffff:".length());
        }
        if ("0:0:0:0:0:0:0:1".equals(normalized) || "::1".equals(normalized)) {
            return "127.0.0.1";
        }
        return normalized;
    }
}
