package ru.liptsoft.demo.whisper.batch.configuration;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class ServiceConfiguration {
    @Bean
    public RestTemplate whisperRestTemplate(RestTemplateBuilder builder,
                                            BatchConversationAnalysisProperties properties) {
        return builder
                .setConnectTimeout(properties.getWhisper().getConnectTimeout())
                .setReadTimeout(properties.getWhisper().getReadTimeout())
                .build();
    }

    @Bean
    public RestTemplate ollamaRestTemplate(RestTemplateBuilder builder,
                                           BatchConversationAnalysisProperties properties) {
        return builder
                .setConnectTimeout(properties.getOllama().getConnectTimeout())
                .setReadTimeout(properties.getOllama().getReadTimeout())
                .build();
    }

    @Bean(name = "batchJobExecutor", destroyMethod = "shutdown")
    public ThreadPoolExecutor batchJobExecutor(BatchConversationAnalysisProperties properties) {
        AtomicInteger counter = new AtomicInteger(1);
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("batch-job-worker-" + counter.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
        int poolSize = Math.max(1, properties.getProcessing().getMaxParallelJobs());
        return new ThreadPoolExecutor(
                poolSize,
                poolSize,
                0L,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(),
                threadFactory
        );
    }
}
