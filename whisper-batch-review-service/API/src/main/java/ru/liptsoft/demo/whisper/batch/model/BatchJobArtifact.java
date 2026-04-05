package ru.liptsoft.demo.whisper.batch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BatchJobArtifact {
    private String id;
    private ArtifactType type;
    private String fileName;
    private String relativePath;
    private long sizeBytes;
    private String downloadUrl;
}
