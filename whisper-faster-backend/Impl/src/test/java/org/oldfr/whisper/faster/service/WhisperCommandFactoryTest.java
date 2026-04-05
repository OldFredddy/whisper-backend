package org.oldfr.whisper.faster.service;

import org.junit.jupiter.api.Test;
import org.oldfr.whisper.faster.configuration.WhisperApplicationProperties;
import org.oldfr.whisper.faster.model.TranscriptionParameters;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WhisperCommandFactoryTest {
    @Test
    void shouldSkipLanguageFlagForAutoDetectionAndMapLegacyGpuToCuda() {
        WhisperApplicationProperties properties = new WhisperApplicationProperties();
        properties.setExecutablePath("C:/whisper-faster/whisper-faster.exe");
        properties.setOutputRootDir("C:/whisper-faster/output");
        properties.setWorkspaceRootDir("C:/whisper-faster/work");
        properties.setDevice("gpu");
        properties.setComputeType("float16");
        properties.setThreads(6);

        WhisperCommandFactory subject = new WhisperCommandFactory(properties);
        TranscriptionParameters parameters = new TranscriptionParameters();
        parameters.setModel("medium");
        parameters.setLanguage("auto");
        parameters.setBeamSize(5);
        parameters.setTask("transcribe");

        List<String> command = subject.build(Path.of("C:/input/test.wav"), parameters, Path.of("C:/tmp/out"));

        assertThat(command).doesNotContain("--language=auto");
        assertThat(command).contains("--model=medium");
        assertThat(command).contains("--device=cuda");
        assertThat(command).contains("--compute_type=float16");
        assertThat(command).contains("--threads=6");
        assertThat(command).contains("--output_format=txt");
    }
}
