package ru.liptsoft.demo.whisper.batch.util;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;

@Component
public class PathMappingResolver {
    private final BatchConversationAnalysisProperties properties;

    public PathMappingResolver(BatchConversationAnalysisProperties properties) {
        this.properties = properties;
    }

    public String resolveToLocalPath(String rawPath) {
        if (!StringUtils.hasText(rawPath)) {
            return rawPath;
        }
        for (BatchConversationAnalysisProperties.PathMapping mapping : properties.getWhisper().getPathMappings()) {
            if (StringUtils.hasText(mapping.getRemotePrefix()) && rawPath.startsWith(mapping.getRemotePrefix())) {
                String localPrefix = mapping.getLocalPrefix() == null ? "" : mapping.getLocalPrefix();
                return localPrefix + rawPath.substring(mapping.getRemotePrefix().length());
            }
        }
        return rawPath;
    }
}
