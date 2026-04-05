package org.oldfr.whisper.faster.configuration;

import java.util.Set;

public final class WhisperConstants {
    public static final String WAV_EXTENSION = ".wav";
    public static final String TXT_EXTENSION = ".txt";
    public static final String SOURCE_TYPE_UPLOAD = "upload";
    public static final String SOURCE_TYPE_PATH = "path";
    public static final Set<String> FORBIDDEN_ADDITIONAL_ARGUMENT_PREFIXES = Set.of(
            "--device",
            "--output_dir",
            "--output_format",
            "--language",
            "--model",
            "--beam_size",
            "--compute_type",
            "--threads",
            "--beep_off"
    );

    private WhisperConstants() {
        throw new IllegalStateException("No instances");
    }
}
