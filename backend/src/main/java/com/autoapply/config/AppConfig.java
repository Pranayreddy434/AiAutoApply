package com.autoapply.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.nio.file.*;
import java.util.concurrent.Executor;

@Configuration
public class AppConfig {

    @Value("${storage.local.path:./uploads/resumes}")
    private String uploadPath;

    @Bean
    public Path uploadDirectory() throws Exception {
        Path path = Paths.get(uploadPath).toAbsolutePath().normalize();
        Files.createDirectories(path);
        return path;
    }

    @Bean(name = "asyncExecutor")
    public Executor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("AutoApply-Async-");
        executor.initialize();
        return executor;
    }

    @Bean(name = "automationExecutor")
    public Executor automationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("AutoApply-Bot-");
        executor.initialize();
        return executor;
    }
}
