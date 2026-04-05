package ru.liptsoft.demo.whisper.batch.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class InterestScoreParser {
    private static final Pattern SCORE_KEY_PATTERN = Pattern.compile("(?i)(?:score|оценка)\\D{0,10}(100|[1-9]?\\d)");
    private static final Pattern ANY_NUMBER_PATTERN = Pattern.compile("(?<!\\d)(100|[1-9]?\\d)(?!\\d)");

    private final ObjectMapper objectMapper;

    public InterestScoreParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public int parse(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw new IllegalArgumentException("Ollama returned an empty interestingness response");
        }

        String sanitized = stripCodeFences(raw.trim());

        Integer fromJson = tryParseJson(sanitized);
        if (fromJson != null) {
            return clamp(fromJson);
        }

        Matcher scoreMatcher = SCORE_KEY_PATTERN.matcher(sanitized);
        if (scoreMatcher.find()) {
            return clamp(Integer.parseInt(scoreMatcher.group(1)));
        }

        Matcher anyNumberMatcher = ANY_NUMBER_PATTERN.matcher(sanitized);
        if (anyNumberMatcher.find()) {
            return clamp(Integer.parseInt(anyNumberMatcher.group(1)));
        }

        throw new IllegalArgumentException("Unable to parse interestingness score from Ollama response: " + raw);
    }

    private Integer tryParseJson(String raw) {
        try {
            JsonNode root = objectMapper.readTree(raw);
            JsonNode scoreNode = root.path("score");
            if (!scoreNode.isMissingNode() && !scoreNode.isNull() && scoreNode.canConvertToInt()) {
                return scoreNode.asInt();
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private String stripCodeFences(String raw) {
        String sanitized = raw;
        if (sanitized.startsWith("```")) {
            sanitized = sanitized.replaceFirst("^```(?:json)?\\s*", "");
            sanitized = sanitized.replaceFirst("\\s*```$", "");
        }
        return sanitized.trim();
    }

    private int clamp(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 100) {
            return 100;
        }
        return value;
    }
}
