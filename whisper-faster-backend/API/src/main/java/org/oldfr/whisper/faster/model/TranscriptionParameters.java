package org.oldfr.whisper.faster.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class TranscriptionParameters implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Optional language hint. Use null/blank/auto to let whisper detect the language automatically.
     */
    private String language = "auto";

    @NotBlank
    private String model;

    @Min(1)
    @Max(32)
    private Integer beamSize = 5;

    private String task;
    private BigDecimal temperature;
    private String initialPrompt;
    private List<String> additionalArguments = new ArrayList<>();
}
