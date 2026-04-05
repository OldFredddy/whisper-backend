package ru.liptsoft.demo.whisper.batch.model;

import lombok.Data;
import ru.liptsoft.demo.whisper.batch.model.BatchJobItemStatus;

@Data
public class BatchJobFileState {
    private String sourceFileName;
    private String sourceRelativePath;
    private BatchJobItemStatus status;
    private Integer interestingnessScore;
    private boolean keywordMatchOverride;
    private String matchedKeyword;
    private String transcriptionFilePath;
    private String overviewArtifactId;
    private String translationArtifactId;
    private String overviewFileName;
    private String translationFileName;
    private String errorMessage;
}
