package ru.liptsoft.demo.whisper.batch.util;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class DirectoryPathNormalizer {
    public String normalizeRawInput(String rawValue) {
        if (!StringUtils.hasText(rawValue)) {
            return rawValue;
        }
        String value = rawValue.trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1).trim();
        }
        if (looksJsonEscapedWindowsPath(value)) {
            value = decodeEscapedBackslashes(value);
        }
        return value;
    }

    private boolean looksJsonEscapedWindowsPath(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        return value.startsWith("\\\\\\\\")
                || value.matches("^[A-Za-z]:\\\\\\\\.*")
                || value.contains("\\\\\\\\")
                || value.contains("/\\\\")
                || value.contains("\\\\/");
    }

    private String decodeEscapedBackslashes(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current == '\\' && index + 1 < value.length() && value.charAt(index + 1) == '\\') {
                builder.append('\\');
                index++;
            } else {
                builder.append(current);
            }
        }
        return builder.toString();
    }
}
