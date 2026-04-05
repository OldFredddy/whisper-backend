package org.oldfr.whisper.faster.service;

import org.oldfr.whisper.faster.model.TranscribePathRequest;
import org.oldfr.whisper.faster.model.TranscribeUploadRequest;
import org.oldfr.whisper.faster.model.TranscriptionResponse;
import org.springframework.web.multipart.MultipartFile;

public interface WhisperRecognitionService {
    TranscriptionResponse transcribeUpload(MultipartFile file, TranscribeUploadRequest request, String clientIp, String requestId);

    TranscriptionResponse transcribePath(TranscribePathRequest request, String clientIp, String requestId);
}
