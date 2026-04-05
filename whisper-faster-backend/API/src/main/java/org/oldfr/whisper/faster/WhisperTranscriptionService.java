package org.oldfr.whisper.faster;

import org.oldfr.whisper.faster.model.TranscribePathRequest;
import org.oldfr.whisper.faster.model.TranscribeUploadRequest;
import org.oldfr.whisper.faster.model.TranscriptionResponse;

import java.nio.file.Path;

public interface WhisperTranscriptionService {
    TranscriptionResponse transcribeByPath(TranscribePathRequest request);

    TranscriptionResponse transcribeByUpload(Path file, TranscribeUploadRequest request);
}


