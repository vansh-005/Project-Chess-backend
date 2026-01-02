package com.example.orchestrator.config;

import com.example.orchestrator.events.PgnEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.*;

@Configuration
@Slf4j
public class ExecutorConfig {

    private final int CPU_COUNT = Runtime.getRuntime().availableProcessors();

    @Value("${lichess.polling.poll-size:8}")
    private Integer pollingPoolSize;

    @Value("${lichess.streaming.pool-size}")
    private Integer streamingPoolSize;

    @Value("${engine-service.max-available-workers}")
    private Integer enginePoolSize;

    @Bean(name = "priorityFetchExecutor")
    public Executor getPriorityFetchExecutor() {
        return Executors.newFixedThreadPool(4);
    }

    @Bean("roundPollingExecutor")
    public ScheduledExecutorService getRoundPollingExecutor() {
        // Scheduled thread pool for periodic polling
        return Executors.newScheduledThreadPool(Math.max(1, pollingPoolSize));
    }

    @Bean(name = "taskExecutor")
    public TaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor t = new ThreadPoolTaskExecutor();
        t.setCorePoolSize(4);
        t.setMaxPoolSize(4);
        t.setQueueCapacity(200);
        t.setThreadNamePrefix("async-");
        t.initialize();
        return t;
    }

    @Bean(name = "roundStreamingExecutor")
    public ExecutorService getRoundStreamingExecutor() {
        return Executors.newFixedThreadPool(streamingPoolSize);
    }

    // Classification pool: CPU-light parsing + classification
    @Bean(name = "classificationExecutor")
    public ThreadPoolTaskExecutor classificationExecutor() {
        ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
        e.setCorePoolSize(CPU_COUNT);              // e.g. 8
        e.setMaxPoolSize(Math.max(CPU_COUNT * 2, CPU_COUNT + 2));
        e.setQueueCapacity(500);             // bounded
        e.setThreadNamePrefix("classify-");
        e.initialize();
        return e;
    }
    // Engine caller pool: limit blocking WebClient.block() threads to semaphore size,
    // but keep a small pool for retries/overhead
    @Bean
    public ThreadPoolTaskExecutor engineCallerExecutor() {
        ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
        e.setCorePoolSize(enginePoolSize);                // align with engine worker count
        e.setMaxPoolSize(enginePoolSize*2);
        e.setQueueCapacity(200);
        e.setThreadNamePrefix("engine-call-");
        e.initialize();
        return e;
    }

    @Bean(name = "eventHandlerExecutor")
    public ThreadPoolTaskExecutor eventHandlerExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(8);
        exec.setMaxPoolSize(32);
        exec.setQueueCapacity(1000);
        exec.setThreadNamePrefix("event-exec-");
        exec.initialize();
        return exec;
    }
    @Bean(name = "workerExecutor")
    public ThreadPoolTaskExecutor workerExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(8);
        exec.setMaxPoolSize(32);
        exec.setQueueCapacity(500);
        exec.setThreadNamePrefix("worker-exec-");
        exec.initialize();
        return exec;
    }

    @Bean(name = "notificationExecutor")
    public ThreadPoolTaskExecutor notificationExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(4);
        exec.setMaxPoolSize(8);
        exec.setQueueCapacity(200);
        exec.setThreadNamePrefix("notification-exec-");
        exec.setRejectedExecutionHandler((r, e) -> {
            log.warn("Notification task dropped due to executor saturation");
        });
        exec.setWaitForTasksToCompleteOnShutdown(true);
        exec.setAwaitTerminationSeconds(10);
        exec.initialize();
        return exec;
    }

    @Bean("engineSemaphore")
    public Semaphore engineSemaphore() {
        return new Semaphore(enginePoolSize); // set to engine pool size
    }

    @Bean
    public BlockingQueue<PgnEvent> classificationQueue() {
        return new LinkedBlockingQueue<>(2000); // tune according to memory & expected bursts
    }
}

