package org.oldfr.whisper.faster.service;

import lombok.RequiredArgsConstructor;
import org.oldfr.whisper.faster.configuration.WhisperApplicationProperties;
import org.oldfr.whisper.faster.configuration.WhisperConstants;
import org.oldfr.whisper.faster.model.TranscriptionParameters;
import org.oldfr.whisper.faster.model.exception.WhisperInvalidRequestException;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class WhisperCommandFactory {
    private final WhisperApplicationProperties properties;

    public List<String> build(Path sourceFile, TranscriptionParameters parameters, Path processOutputDir) {
        if (sourceFile == null) {
            throw new IllegalArgumentException("sourceFile cannot be null");
        }
        if (processOutputDir == null) {
            throw new IllegalArgumentException("processOutputDir cannot be null");
        }
        if (parameters == null) {
            throw new IllegalArgumentException("parameters cannot be null");
        }
        if (!StringUtils.hasText(parameters.getModel())) {
            throw new WhisperInvalidRequestException("Model cannot be blank");
        }

        List<String> command = new ArrayList<>();
        command.add(properties.getExecutablePathAsPath().toString());
        command.add(sourceFile.toAbsolutePath().normalize().toString());
        command.add("--model=" + parameters.getModel().trim());
        command.add("--device=" + properties.resolveDeviceArgument());

        if (shouldSendLanguage(parameters.getLanguage())) {
            command.add("--language=" + parameters.getLanguage().trim());
        }

        command.add("--output_dir");
        command.add(processOutputDir.toAbsolutePath().normalize().toString());
        command.add("--output_format=" + properties.resolveOutputFormatArgument());

        String computeType = properties.resolveComputeTypeArgument();
        if (StringUtils.hasText(computeType)) {
            command.add("--compute_type=" + computeType);
        }

        Integer threads = properties.getThreads();
        if (threads != null && threads > 0) {
            command.add("--threads=" + threads);
        }

        command.add("--beep_off");
        Integer beamSize = parameters.getBeamSize() == null ? 5 : parameters.getBeamSize();
        command.add("--beam_size=" + beamSize);

        if (StringUtils.hasText(parameters.getTask())) {
            command.add("--task=" + parameters.getTask().trim());
        }
        if (parameters.getTemperature() != null) {
            command.add("--temperature=" + parameters.getTemperature().stripTrailingZeros().toPlainString());
        }
        if (StringUtils.hasText(parameters.getInitialPrompt())) {
            command.add("--initial_prompt=" + parameters.getInitialPrompt());
        }

        if (!CollectionUtils.isEmpty(parameters.getAdditionalArguments())) {
            for (String argument : parameters.getAdditionalArguments()) {
                command.add(sanitizeAdditionalArgument(argument));
            }
        }
        return command;
    }

    private boolean shouldSendLanguage(String language) {
        if (!StringUtils.hasText(language)) {
            return false;
        }
        String normalized = language.trim();
        return !"auto".equalsIgnoreCase(normalized) && !"detect".equalsIgnoreCase(normalized);
    }

    private String sanitizeAdditionalArgument(String argument) {
        if (!StringUtils.hasText(argument)) {
            throw new WhisperInvalidRequestException("Additional argument cannot be blank");
        }

        String trimmed = argument.trim();
        if (trimmed.contains("\n") || trimmed.contains("\r") || trimmed.indexOf('\u0000') >= 0 || trimmed.contains(" ")) {
            throw new WhisperInvalidRequestException("Invalid additional argument: " + trimmed);
        }

        for (String prefix : WhisperConstants.FORBIDDEN_ADDITIONAL_ARGUMENT_PREFIXES) {
            if (trimmed.startsWith(prefix)) {
                throw new WhisperInvalidRequestException("Additional argument is not allowed: " + trimmed);
            }
        }
        return trimmed;
    }
}
