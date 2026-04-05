package ru.liptsoft.demo.whisper.batch.util;

import org.junit.jupiter.api.Test;
import ru.liptsoft.demo.whisper.batch.configuration.BatchConversationAnalysisProperties;

import static org.assertj.core.api.Assertions.assertThat;

class PathMappingResolverTest {
    @Test
    void shouldMapRemotePrefixToLocalPrefix() {
        BatchConversationAnalysisProperties properties = new BatchConversationAnalysisProperties();
        BatchConversationAnalysisProperties.PathMapping mapping = new BatchConversationAnalysisProperties.PathMapping();
        mapping.setRemotePrefix("/container/output");
        mapping.setLocalPrefix("/mnt/whisper/output");
        properties.getWhisper().getPathMappings().add(mapping);

        PathMappingResolver subject = new PathMappingResolver(properties);

        assertThat(subject.resolveToLocalPath("/container/output/abc.txt"))
                .isEqualTo("/mnt/whisper/output/abc.txt");
    }
}
