package org.oldfr.whisper.faster.configuration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
@EnableConfigurationProperties(WhisperApplicationProperties.class)
public class WhisperExecutorConfiguration {
    @Bean(destroyMethod = "shutdown")
    public ThreadPoolExecutor whisperExecutorService(WhisperApplicationProperties properties) {
        AtomicInteger counter = new AtomicInteger(0);
        return new ThreadPoolExecutor(
                properties.getParallelism(),
                properties.getParallelism(),
                0L,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(),
                runnable -> {
                    Thread thread = new Thread(runnable);
                    thread.setName("whisper-worker-" + counter.incrementAndGet());
                    thread.setDaemon(false);
                    return thread;
                }
        );
    }

    @Bean(destroyMethod = "shutdown")
    public ExecutorService whisperProcessOutputExecutorService() {
        AtomicInteger counter = new AtomicInteger(0);
        return Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("whisper-output-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
    }
}
