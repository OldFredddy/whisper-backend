package ru.liptsoft.demo.whisper.batch.store;

import org.springframework.stereotype.Component;
import ru.liptsoft.demo.whisper.batch.exception.BatchJobNotFoundException;
import ru.liptsoft.demo.whisper.batch.model.BatchJobState;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryBatchJobStore {
    private final ConcurrentHashMap<String, BatchJobState> jobsById = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Set<String>> jobIdsByClientId = new ConcurrentHashMap<>();

    public BatchJobState save(BatchJobState job) {
        jobsById.put(job.getId(), job);
        jobIdsByClientId.computeIfAbsent(job.getClientId(), key -> ConcurrentHashMap.newKeySet())
                .add(job.getId());
        return job;
    }

    public Optional<BatchJobState> findById(String jobId) {
        return Optional.ofNullable(jobsById.get(jobId));
    }

    public BatchJobState requireById(String jobId) {
        return findById(jobId)
                .orElseThrow(() -> new BatchJobNotFoundException("Job not found: " + jobId));
    }

    public BatchJobState requireOwnedBy(String clientId, String jobId) {
        BatchJobState job = requireById(jobId);
        if (!Objects.equals(job.getClientId(), clientId)) {
            throw new BatchJobNotFoundException("Job not found: " + jobId);
        }
        return job;
    }

    public List<BatchJobState> findByClientId(String clientId) {
        return jobIdsByClientId.getOrDefault(clientId, Set.of())
                .stream()
                .map(jobsById::get)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(BatchJobState::getCreatedAt).reversed())
                .toList();
    }

    public List<BatchJobState> findAll() {
        return jobsById.values().stream()
                .sorted(Comparator.comparing(BatchJobState::getCreatedAt).reversed())
                .toList();
    }

    public List<String> getKnownClientIds() {
        return jobIdsByClientId.keySet().stream().sorted().toList();
    }
}
