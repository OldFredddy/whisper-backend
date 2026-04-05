package ru.liptsoft.demo.whisper.batch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BatchJobFileResult {
    private String sourceFileName;
    private String sourceRelativePath;
    private BatchJobItemStatus status;
    private Integer interestingnessScore;
    private boolean keywordMatchOverride;
    private String matchedKeyword;
    private String transcriptionFilePath;
    private String overviewFileName;
    private String overviewDownloadUrl;
    private String translationFileName;
    private String translationDownloadUrl;
    private String errorMessage;
}
