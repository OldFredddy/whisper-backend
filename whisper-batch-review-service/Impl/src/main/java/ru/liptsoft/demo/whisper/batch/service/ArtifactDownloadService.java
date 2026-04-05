package ru.liptsoft.demo.whisper.batch.service;

import org.springframework.stereotype.Service;
import ru.liptsoft.demo.whisper.batch.exception.BatchJobNotFoundException;
import ru.liptsoft.demo.whisper.batch.model.BatchJobArtifactState;
import ru.liptsoft.demo.whisper.batch.model.BatchJobState;
import ru.liptsoft.demo.whisper.batch.store.InMemoryBatchJobStore;

import java.nio.file.Files;

@Service
public class ArtifactDownloadService {
    private final InMemoryBatchJobStore store;

    public ArtifactDownloadService(InMemoryBatchJobStore store) {
        this.store = store;
    }

    public BatchJobArtifactState getOwnedArtifact(String clientId, String jobId, String artifactId) {
        BatchJobState job = store.requireOwnedBy(clientId, jobId);
        BatchJobArtifactState artifact = job.getArtifacts().stream()
                .filter(item -> artifactId.equals(item.getId()))
                .findFirst()
                .orElseThrow(() -> new BatchJobNotFoundException("Artifact not found: " + artifactId));
        if (artifact.getAbsolutePath() == null || !Files.isRegularFile(artifact.getAbsolutePath())) {
            throw new BatchJobNotFoundException("Artifact file not found: " + artifactId);
        }
        return artifact;
    }
}
