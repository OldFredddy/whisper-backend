package org.oldfr.whisper.faster.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.oldfr.whisper.faster.configuration.WhisperApplicationProperties;
import org.oldfr.whisper.faster.configuration.WhisperConstants;
import org.oldfr.whisper.faster.model.InternalTranscriptionResult;
import org.oldfr.whisper.faster.model.TranscriptionParameters;
import org.oldfr.whisper.faster.model.exception.WhisperExecutionException;
import org.oldfr.whisper.faster.model.exception.WhisperTaskCancelledException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
@RequiredArgsConstructor
public class FasterWhisperProcessService {
    private final WhisperApplicationProperties properties;
    private final WhisperCommandFactory whisperCommandFactory;
    private final ExecutorService whisperProcessOutputExecutorService;
    private final WhisperTaskRegistry whisperTaskRegistry;

    public InternalTranscriptionResult transcribe(String taskId,
                                                  Path sourceFile,
                                                  TranscriptionParameters parameters,
                                                  Path processOutputDir) {
        List<String> command = whisperCommandFactory.build(sourceFile, parameters, processOutputDir);
        whisperTaskRegistry.attachCommand(
                taskId,
                command,
                properties.resolveDeviceArgument(),
                properties.resolveComputeTypeArgument(),
                properties.getThreads(),
                properties.resolveOutputFormatArgument()
        );
        log.info("Starting whisper task [{}] with device [{}], compute_type [{}], threads [{}]", taskId,
                properties.resolveDeviceArgument(), properties.resolveComputeTypeArgument(), properties.getThreads());

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        Process process = null;
        Future<String> outputFuture = null;
        try {
            process = processBuilder.start();
            whisperTaskRegistry.attachProcess(taskId, process);
            Process processRef = process;
            outputFuture = whisperProcessOutputExecutorService.submit(() -> readProcessOutput(processRef));

            boolean finished = process.waitFor(properties.getTimeoutMinutes(), TimeUnit.MINUTES);
            if (!finished) {
                destroyProcess(process);
                String processOutput = safeCollectProcessOutput(outputFuture);
                whisperTaskRegistry.attachProcessOutput(taskId, processOutput);
                throw new WhisperExecutionException("Whisper process timeout for file: " + sourceFile);
            }

            String processOutput = safeCollectProcessOutput(outputFuture);
            whisperTaskRegistry.attachProcessOutput(taskId, processOutput);

            int exitCode = process.exitValue();
            whisperTaskRegistry.attachExitCode(taskId, exitCode);
            if (exitCode != 0) {
                if (whisperTaskRegistry.isCancelRequested(taskId) || Thread.currentThread().isInterrupted()) {
                    throw new WhisperTaskCancelledException("Whisper task was cancelled");
                }
                throw new WhisperExecutionException(buildFailureMessage(sourceFile, exitCode, processOutput));
            }

            Path producedOutputFile = resolveProducedOutputFile(processOutputDir, sourceFile);
            String text = Files.readString(producedOutputFile, StandardCharsets.UTF_8);
            return InternalTranscriptionResult.builder()
                    .outputFile(producedOutputFile)
                    .text(text)
                    .exitCode(exitCode)
                    .processOutput(processOutput)
                    .build();
        } catch (InterruptedException e) {
            destroyProcess(process);
            if (outputFuture != null) {
                outputFuture.cancel(true);
            }
            Thread.currentThread().interrupt();
            throw new WhisperTaskCancelledException("Whisper task was interrupted", e);
        } catch (IOException e) {
            throw new WhisperExecutionException("Cannot execute whisper process", e);
        } finally {
            whisperTaskRegistry.clearProcess(taskId);
        }
    }

    private String readProcessOutput(Process process) {
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                log.info("faster-whisper> {}", line);
                result.append(line).append(System.lineSeparator());
            }
            return result.toString();
        } catch (IOException e) {
            return result.toString();
        }
    }

    private String safeCollectProcessOutput(Future<String> outputFuture) {
        if (outputFuture == null) {
            return "";
        }
        try {
            return outputFuture.get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new WhisperTaskCancelledException("Interrupted while reading whisper output", e);
        } catch (CancellationException e) {
            return "";
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                log.warn("Unable to fully collect whisper output: {}", runtimeException.getMessage());
            } else {
                log.warn("Unable to fully collect whisper output: {}", e.getMessage());
            }
            return "";
        } catch (TimeoutException e) {
            String partial = tryGetProcessOutput(outputFuture);
            if (StringUtils.hasText(partial)) {
                log.warn("Whisper process output collection timed out, using partial output tail");
                return partial;
            }
            log.warn("Whisper process output collection timed out, continuing without captured output tail");
            return "";
        }
    }

    private String tryGetProcessOutput(Future<String> outputFuture) {
        try {
            return outputFuture.get(500, TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {
            return "";
        }
    }

    private Path resolveProducedOutputFile(Path processOutputDir, Path sourceFile) throws IOException {
        String sourceBaseName = fileBaseName(sourceFile);
        Path candidate = findProducedOutputFile(processOutputDir, sourceBaseName);
        if (candidate != null) {
            return candidate;
        }
        Path fallbackRoot = processOutputDir == null ? null : processOutputDir.getParent();
        if (fallbackRoot != null && !fallbackRoot.equals(processOutputDir)) {
            candidate = findProducedOutputFile(fallbackRoot, sourceBaseName);
            if (candidate != null) {
                return candidate;
            }
        }
        throw new WhisperExecutionException("No .txt output file produced in directory: " + processOutputDir);
    }

    private Path findProducedOutputFile(Path searchRoot, String sourceBaseName) throws IOException {
        if (searchRoot == null || !Files.exists(searchRoot)) {
            return null;
        }
        try (var files = Files.walk(searchRoot)) {
            return files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(WhisperConstants.TXT_EXTENSION))
                    .max(Comparator
                            .comparingInt((Path path) -> candidatePriority(path, sourceBaseName))
                            .thenComparingLong(this::lastModifiedMillis)
                            .thenComparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                    .orElse(null);
        }
    }

    private int candidatePriority(Path candidate, String sourceBaseName) {
        String candidateBaseName = fileBaseName(candidate);
        String source = sourceBaseName == null ? "" : sourceBaseName.toLowerCase(Locale.ROOT);
        String value = candidateBaseName.toLowerCase(Locale.ROOT);
        if (value.equals(source)) {
            return 3;
        }
        if (value.startsWith(source)) {
            return 2;
        }
        if (value.contains(source)) {
            return 1;
        }
        return 0;
    }

    private String fileBaseName(Path path) {
        String fileName = path.getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        return dotIndex > 0 ? fileName.substring(0, dotIndex) : fileName;
    }

    private long lastModifiedMillis(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            return Long.MIN_VALUE;
        }
    }

    private String buildFailureMessage(Path sourceFile, int exitCode, String processOutput) {
        String normalizedOutput = safeOutput(processOutput);
        if (containsUnsupportedDevice(normalizedOutput)) {
            return "Whisper process finished with exit code " + exitCode
                    + ". faster-whisper.exe rejected device ['" + properties.getDevice() + "']"
                    + ". Use whisper.device=cuda (or cpu/auto). Output: " + normalizedOutput;
        }
        return "Whisper process finished with exit code " + exitCode
                + ". File: " + sourceFile
                + ". Output: " + normalizedOutput;
    }

    private boolean containsUnsupportedDevice(String processOutput) {
        if (!StringUtils.hasText(processOutput)) {
            return false;
        }
        String lower = processOutput.toLowerCase(Locale.ROOT);
        return lower.contains("unsupported device") || lower.contains("valueerror: unsupported device");
    }

    private String safeOutput(String processOutput) {
        if (!StringUtils.hasText(processOutput)) {
            return "<empty>";
        }
        String normalized = processOutput.strip();
        if (normalized.length() <= 8000) {
            return normalized;
        }
        return normalized.substring(normalized.length() - 8000);
    }

    private void destroyProcess(Process process) {
        if (process == null || !process.isAlive()) {
            return;
        }
        process.destroy();
        try {
            if (!process.waitFor(properties.getCancelDestroyGraceSeconds(), TimeUnit.SECONDS) && process.isAlive()) {
                process.destroyForcibly();
            }
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }
}
