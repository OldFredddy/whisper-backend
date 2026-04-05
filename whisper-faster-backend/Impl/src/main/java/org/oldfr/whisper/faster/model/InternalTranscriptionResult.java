package org.oldfr.whisper.faster.model;

import lombok.Builder;
import lombok.Value;

import java.nio.file.Path;

@Value
@Builder
public class InternalTranscriptionResult {
    Path outputFile;
    String text;
    int exitCode;
    String processOutput;
}


