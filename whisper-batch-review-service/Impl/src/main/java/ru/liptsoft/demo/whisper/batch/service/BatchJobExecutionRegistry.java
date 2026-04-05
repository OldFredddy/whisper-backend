package ru.liptsoft.demo.whisper.batch.service;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;

@Component
public class BatchJobExecutionRegistry {
    private final ConcurrentHashMap<String, Future<?>> futuresByJobId = new ConcurrentHashMap<>();

    public void register(String jobId, Future<?> future) {
        futuresByJobId.put(jobId, future);
    }

    public void unregister(String jobId) {
        futuresByJobId.remove(jobId);
    }

    public boolean cancel(String jobId) {
        Future<?> future = futuresByJobId.get(jobId);
        return future != null && future.cancel(true);
    }

    public Optional<Future<?>> find(String jobId) {
        return Optional.ofNullable(futuresByJobId.get(jobId));
    }

    public int activeTrackedJobs() {
        return futuresByJobId.size();
    }
}
