package ru.liptsoft.demo.whisper.batch.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FileNameFactoryTest {
    private final FileNameFactory subject = new FileNameFactory();

    @Test
    void shouldGenerateRussianOverviewNameWithScorePrefix() {
        assertThat(subject.overviewFileName(Path.of("call_01.wav"), 29))
                .isEqualTo("29_call_01 - 1. Обзорно о чем говорили.txt");
    }

    @Test
    void shouldGenerateRussianTranslationNameWithScorePrefix() {
        assertThat(subject.translationFileName(Path.of("call_01.wav"), 29))
                .isEqualTo("29_call_01 - 2. Перевод транскрибации на русский.txt");
    }

    @Test
    void shouldExposeStableBaseNamesForExistingFilesLookup() {
        assertThat(subject.overviewBaseName(Path.of("call_01.wav")))
                .isEqualTo("call_01 - 1. Обзорно о чем говорили.txt");
        assertThat(subject.translationBaseName(Path.of("call_01.wav")))
                .isEqualTo("call_01 - 2. Перевод транскрибации на русский.txt");
    }
}
