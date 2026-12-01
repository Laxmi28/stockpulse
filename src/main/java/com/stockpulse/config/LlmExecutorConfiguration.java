package com.stockpulse.config;

import java.util.concurrent.ExecutorService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides the isolated executor used for blocking language-model calls. */
@Configuration
public class LlmExecutorConfiguration {

    /** Creates one virtual thread for each submitted LLM task. */
    @Bean(name = "llmExecutor", destroyMethod = "close")
    ExecutorService llmExecutor() {
        return java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor();
    }
}