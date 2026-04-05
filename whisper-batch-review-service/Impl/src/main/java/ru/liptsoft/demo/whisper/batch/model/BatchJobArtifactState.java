package ru.liptsoft.demo.whisper.batch.model;

import lombok.Data;
import ru.liptsoft.demo.whisper.batch.model.ArtifactType;

import java.nio.file.Path;

@Data
public class BatchJobArtifactState {
    private String id;
    private ArtifactType type;
    private String fileName;
    private String relativePath;
    private Path absolutePath;
    private long sizeBytes;
}
