package org.oldfr.whisper.faster.configuration;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;

import static org.oldfr.whisper.faster.configuration.WhisperApplicationProperties.PREFIX;

@Data
@Validated
@ConfigurationProperties(prefix = PREFIX)
public class WhisperApplicationProperties {
    public static final String PREFIX = "whisper";

    @NotBlank
    private String executablePath;

    @NotBlank
    private String outputRootDir;

    @NotBlank
    private String workspaceRootDir;

    @NotBlank
    private String device = "cuda";

    private String computeType = "auto";

    @NotBlank
    private String outputFormat = "txt";

    @Min(1)
    @Max(64)
    private Integer threads;

    @Min(1)
    @Max(8)
    private int parallelism = 1;

    @Min(1)
    private long timeoutMinutes = 240;

    @NotBlank
    private String requestIdHeaderName = "X-Request-ID";

    @Min(10)
    private int taskHistoryLimit = 2000;

    @Min(1)
    @Max(30)
    private int cancelDestroyGraceSeconds = 3;

    public Path getExecutablePathAsPath() {
        return Path.of(executablePath);
    }

    public Path getOutputRootDirAsPath() {
        return Path.of(outputRootDir);
    }

    public Path getWorkspaceRootDirAsPath() {
        return Path.of(workspaceRootDir);
    }

    public String resolveDeviceArgument() {
        String normalized = normalizeToken(device);
        if (!StringUtils.hasText(normalized)) {
            return "cuda";
        }
        return switch (normalized.toLowerCase()) {
            case "gpu", "nvidia", "cuda" -> "cuda";
            case "cpu" -> "cpu";
            case "auto" -> "auto";
            default -> normalized;
        };
    }

    public String resolveComputeTypeArgument() {
        return normalizeToken(computeType);
    }

    public String resolveOutputFormatArgument() {
        String normalized = normalizeToken(outputFormat);
        return StringUtils.hasText(normalized) ? normalized : "txt";
    }

    private String normalizeToken(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
