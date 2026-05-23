package com.scheduler.worker;

import com.scheduler.worker.model.*;
import com.scheduler.worker.repository.DeadLetterJobRepository;
import com.scheduler.worker.repository.JobRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Main worker node. Continuously polls Redis priority queues for jobs,
 * executes them, and reports results back to PostgreSQL.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WorkerNode {

    private static final String QUEUE_KEY_PREFIX = "jobs:queue:";
    private static final JobPriority[] PRIORITY_ORDER = {
            JobPriority.CRITICAL, JobPriority.HIGH, JobPriority.NORMAL, JobPriority.LOW
    };

    private final RedisTemplate<String, String> redisTemplate;
    private final JobRepository jobRepository;
    private final DeadLetterJobRepository deadLetterJobRepository;
    private final JobExecutor jobExecutor;
    private final WorkerRegistry workerRegistry;

    @Value("${worker.concurrency:4}")
    private int concurrency;

    @Value("${retry.backoff-base-seconds:10}")
    private int backoffBaseSeconds;

    @Value("${retry.backoff-multiplier:2}")
    private int backoffMultiplier;

    private ExecutorService executorService;
    private final AtomicBoolean running = new AtomicBoolean(false);

    @PostConstruct
    public void start() {
        running.set(true);
        executorService = Executors.newFixedThreadPool(concurrency);

        for (int i = 0; i < concurrency; i++) {
            executorService.submit(this::pollLoop);
        }

        log.info("WorkerNode started with {} concurrent threads", concurrency);
    }

    @PreDestroy
    public void stop() {
        running.set(false);
        if (executorService != null) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        log.info("WorkerNode stopped");
    }

    private void pollLoop() {
        while (running.get()) {
            try {
                boolean processed = pollAndExecute();
                if (!processed) {
                    // No jobs found, wait before polling again
                    Thread.sleep(1000);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error in poll loop", e);
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /**
     * Attempts to pop a job from Redis queues in priority order.
     * CRITICAL > HIGH > NORMAL > LOW
     */
    private boolean pollAndExecute() {
        for (JobPriority priority : PRIORITY_ORDER) {
            String queueKey = QUEUE_KEY_PREFIX + priority.name();

            // Atomic pop from sorted set (lowest score = earliest scheduled)
            Set<ZSetOperations.TypedTuple<String>> result = redisTemplate.opsForZSet().popMin(queueKey, 1);

            if (result != null && !result.isEmpty()) {
                ZSetOperations.TypedTuple<String> entry = result.iterator().next();
                String jobIdStr = entry.getValue();

                if (jobIdStr != null) {
                    processJob(UUID.fromString(jobIdStr));
                    return true;
                }
            }
        }
        return false;
    }

    private void processJob(UUID jobId) {
        Optional<Job> optJob = jobRepository.findById(jobId);
        if (optJob.isEmpty()) {
            log.warn("Job not found in database: id={}", jobId);
            return;
        }

        Job job = optJob.get();

        // Mark as RUNNING
        job.setStatus(JobStatus.RUNNING);
        job.setWorkerId(workerRegistry.getWorkerId());
        job.setStartedAt(OffsetDateTime.now());
        job.setUpdatedAt(OffsetDateTime.now());
        jobRepository.save(job);

        try {
            jobExecutor.execute(job);

            // Success
            job.setStatus(JobStatus.COMPLETED);
            job.setCompletedAt(OffsetDateTime.now());
            job.setUpdatedAt(OffsetDateTime.now());
            jobRepository.save(job);

            log.info("Job completed: id={}, name={}", job.getId(), job.getName());

        } catch (Exception e) {
            log.error("Job execution failed: id={}, name={}, error={}", job.getId(), job.getName(), e.getMessage());
            handleFailure(job, e.getMessage());
        }
    }

    private void handleFailure(Job job, String errorMessage) {
        job.setAttemptCount(job.getAttemptCount() + 1);
        job.setLastError(errorMessage);
        job.setUpdatedAt(OffsetDateTime.now());

        if (job.getAttemptCount() >= job.getMaxAttempts()) {
            // Exhausted retries — move to dead letter
            job.setStatus(JobStatus.DEAD);
            jobRepository.save(job);

            DeadLetterJob dlqEntry = DeadLetterJob.builder()
                    .originalJobId(job.getId())
                    .payload(job.getPayload())
                    .failureReason(errorMessage)
                    .build();
            deadLetterJobRepository.save(dlqEntry);

            log.warn("Job moved to dead letter: id={}, attempts={}", job.getId(), job.getAttemptCount());

        } else {
            // Schedule retry with exponential backoff
            long delaySeconds = (long) (backoffBaseSeconds * Math.pow(backoffMultiplier, job.getAttemptCount()));
            OffsetDateTime nextRetry = OffsetDateTime.now().plusSeconds(delaySeconds);

            job.setStatus(JobStatus.PENDING);
            job.setNextRetryAt(nextRetry);
            job.setWorkerId(null);
            job.setStartedAt(null);
            jobRepository.save(job);

            log.info("Job scheduled for retry: id={}, attempt={}/{}, nextRetryAt={}",
                    job.getId(), job.getAttemptCount(), job.getMaxAttempts(), nextRetry);
        }
    }
}
