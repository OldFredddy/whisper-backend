package ru.liptsoft.demo.whisper.batch.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InterestScoreParserTest {
    private final InterestScoreParser subject = new InterestScoreParser(new ObjectMapper());

    @Test
    void shouldParseJsonScore() {
        assertThat(subject.parse("{\"score\":72}"))
                .isEqualTo(72);
    }

    @Test
    void shouldParsePlainTextScore() {
        assertThat(subject.parse("Оценка интересности: 91"))
                .isEqualTo(91);
    }

    @Test
    void shouldParseJsonInsideCodeFence() {
        assertThat(subject.parse("```json\n{\"score\":64}\n```"))
                .isEqualTo(64);
    }
}
