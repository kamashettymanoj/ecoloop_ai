package com.ecoloop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Application events (listing published, request created) are processed
 * asynchronously so the API response is not blocked by agent work.
 */
@Configuration
public class AsyncConfig {

    @Bean(name = "agentExecutor")
    public TaskExecutor agentExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("agent-");
        executor.initialize();
        return executor;
    }
}
