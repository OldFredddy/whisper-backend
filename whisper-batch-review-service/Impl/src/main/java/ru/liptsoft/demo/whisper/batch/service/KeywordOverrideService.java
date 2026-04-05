package ru.liptsoft.demo.whisper.batch.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeywordOverrideService {
    private final BatchConversationAnalysisProperties properties;
    private final ObjectMapper objectMapper;
    private final AtomicReference<LoadedCatalog> cache = new AtomicReference<>(LoadedCatalog.empty());

    public Optional<KeywordMatch> findFirstMatch(String... texts) {
        LoadedCatalog catalog = loadCatalog();
        if (!catalog.enabled || catalog.entries().isEmpty() || texts == null || texts.length == 0) {
            return Optional.empty();
        }
        for (String text : texts) {
            if (!StringUtils.hasText(text)) {
                continue;
            }
            String haystack = catalog.caseSensitive() ? text : text.toLowerCase(Locale.ROOT);
            for (String keyword : catalog.entries()) {
                String needle = catalog.caseSensitive() ? keyword : keyword.toLowerCase(Locale.ROOT);
                if (haystack.contains(needle)) {
                    return Optional.of(new KeywordMatch(keyword));
                }
            }
        }
        return Optional.empty();
    }

    private LoadedCatalog loadCatalog() {
        if (!properties.getKeywordOverride().isEnabled()) {
            return LoadedCatalog.disabled();
        }
        Path jsonFile = resolveConfiguredJsonPath();
        if (jsonFile == null || !Files.isRegularFile(jsonFile) || !Files.isReadable(jsonFile)) {
            return LoadedCatalog.empty();
        }
        try {
            FileTime lastModified = Files.getLastModifiedTime(jsonFile);
            LoadedCatalog current = cache.get();
            if (current.matches(jsonFile, lastModified)) {
                return current;
            }
            LoadedCatalog loaded = parseCatalog(jsonFile, lastModified);
            cache.set(loaded);
            return loaded;
        } catch (IOException e) {
            log.warn("Unable to load keyword override json [{}]: {}", jsonFile, e.getMessage());
            return LoadedCatalog.empty();
        }
    }

    private Path resolveConfiguredJsonPath() {
        String configured = properties.getKeywordOverride().getJsonFile();
        if (!StringUtils.hasText(configured)) {
            return null;
        }
        Path path = Paths.get(configured.trim());
        return path.isAbsolute() ? path.normalize() : path.toAbsolutePath().normalize();
    }

    private LoadedCatalog parseCatalog(Path jsonFile, FileTime lastModified) throws IOException {
        JsonNode root = objectMapper.readTree(Files.readString(jsonFile, StandardCharsets.UTF_8));
        boolean caseSensitive = false;
        Set<String> keywords = new LinkedHashSet<>();

        if (root == null || root.isNull()) {
            return new LoadedCatalog(jsonFile, lastModified, true, false, List.of());
        }
        if (root.isArray()) {
            collectStrings(root, keywords);
        } else if (root.isObject()) {
            caseSensitive = root.path("caseSensitive").asBoolean(false);
            collectStrings(root.path("keywords"), keywords);
            collectStrings(root.path("phrases"), keywords);
            collectStrings(root.path("containsAny"), keywords);
            JsonNode singleKeyword = root.path("keyword");
            if (!singleKeyword.isMissingNode() && singleKeyword.isValueNode()) {
                String value = normalizeKeyword(singleKeyword.asText());
                if (value != null) {
                    keywords.add(value);
                }
            }
        } else if (root.isValueNode()) {
            String value = normalizeKeyword(root.asText());
            if (value != null) {
                keywords.add(value);
            }
        }

        return new LoadedCatalog(jsonFile, lastModified, true, caseSensitive, List.copyOf(keywords));
    }

    private void collectStrings(JsonNode node, Set<String> target) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return;
        }
        if (node.isArray()) {
            node.forEach(item -> {
                if (item != null && item.isValueNode()) {
                    String value = normalizeKeyword(item.asText());
                    if (value != null) {
                        target.add(value);
                    }
                }
            });
            return;
        }
        if (node.isValueNode()) {
            String value = normalizeKeyword(node.asText());
            if (value != null) {
                target.add(value);
            }
        }
    }

    private String normalizeKeyword(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private record LoadedCatalog(Path path,
                                 FileTime lastModified,
                                 boolean enabled,
                                 boolean caseSensitive,
                                 List<String> entries) {
        static LoadedCatalog empty() {
            return new LoadedCatalog(null, null, false, false, List.of());
        }

        static LoadedCatalog disabled() {
            return new LoadedCatalog(null, null, false, false, List.of());
        }

        boolean matches(Path otherPath, FileTime otherLastModified) {
            return enabled
                    && path != null
                    && path.equals(otherPath)
                    && lastModified != null
                    && lastModified.equals(otherLastModified);
        }
    }

    @Getter
    @RequiredArgsConstructor
    public static class KeywordMatch {
        private final String keyword;
    }
}
