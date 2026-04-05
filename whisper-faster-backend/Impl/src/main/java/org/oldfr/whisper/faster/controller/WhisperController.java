package org.oldfr.whisper.faster.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.oldfr.whisper.faster.EndpointConstants;
import org.oldfr.whisper.faster.model.TranscribePathRequest;
import org.oldfr.whisper.faster.model.TranscribeUploadRequest;
import org.oldfr.whisper.faster.model.TranscriptionResponse;
import org.oldfr.whisper.faster.service.ClientIpResolver;
import org.oldfr.whisper.faster.service.RequestIdResolver;
import org.oldfr.whisper.faster.service.WhisperRecognitionService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping(EndpointConstants.TRANSCRIBE_ROOT_HTTP)
public class WhisperController {
    private final WhisperRecognitionService whisperRecognitionService;
    private final ClientIpResolver clientIpResolver;
    private final RequestIdResolver requestIdResolver;

    @Operation(summary = "Transcribe uploaded WAV file")
    @PostMapping(path = EndpointConstants.UPLOAD_HTTP, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TranscriptionResponse transcribeUpload(@RequestPart("file") MultipartFile file,
                                                  @Valid @RequestPart("request") TranscribeUploadRequest request,
                                                  HttpServletRequest servletRequest) {
        return whisperRecognitionService.transcribeUpload(
                file,
                request,
                clientIpResolver.resolve(servletRequest),
                requestIdResolver.resolve(servletRequest)
        );
    }

    @Operation(summary = "Transcribe WAV file by local or UNC path")
    @PostMapping(path = EndpointConstants.PATH_HTTP, consumes = MediaType.APPLICATION_JSON_VALUE)
    public TranscriptionResponse transcribePath(@Valid @RequestBody TranscribePathRequest request,
                                                HttpServletRequest servletRequest) {
        return whisperRecognitionService.transcribePath(
                request,
                clientIpResolver.resolve(servletRequest),
                requestIdResolver.resolve(servletRequest)
        );
    }
}
