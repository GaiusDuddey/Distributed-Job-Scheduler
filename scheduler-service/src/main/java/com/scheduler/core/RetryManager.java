package com.scheduler.core;

import com.scheduler.core.model.DeadLetterJob;
import com.scheduler.core.model.Job;
import com.scheduler.core.model.JobStatus;
import com.scheduler.core.repository.DeadLetterJobRepository;
import com.scheduler.core.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Manages retry logic with exponential backoff and dead-letter handling.
 * Delay formula: base * multiplier^attemptCount
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RetryManager {

    private final JobRepository jobRepository;
    private final DeadLetterJobRepository deadLetterJobRepository;

    @Value("${retry.backoff-base-seconds:10}")
    private int backoffBaseSeconds;

    @Value("${retry.backoff-multiplier:2}")
    private int backoffMultiplier;

    /**
     * Handles a failed job: either schedules a retry or moves to dead letter.
     */
    @Transactional
    public void handleFailure(Job job, String errorMessage) {
        job.setAttemptCount(job.getAttemptCount() + 1);
        job.setLastError(errorMessage);
        job.setUpdatedAt(OffsetDateTime.now());

        if (job.getAttemptCount() >= job.getMaxAttempts()) {
            // Exhausted retries — move to dead letter
            moveToDead(job);
        } else {
            // Schedule retry with exponential backoff
            long delaySeconds = (long) (backoffBaseSeconds * Math.pow(backoffMultiplier, job.getAttemptCount()));
            OffsetDateTime nextRetry = OffsetDateTime.now().plusSeconds(delaySeconds);

            job.setStatus(JobStatus.PENDING);
            job.setNextRetryAt(nextRetry);
            job.setWorkerId(null);
            job.setStartedAt(null);
            jobRepository.save(job);

            log.info("Scheduled retry for job: id={}, attempt={}/{}, nextRetryAt={}",
                    job.getId(), job.getAttemptCount(), job.getMaxAttempts(), nextRetry);
        }
    }

    private void moveToDead(Job job) {
        job.setStatus(JobStatus.DEAD);
        jobRepository.save(job);

        DeadLetterJob dlqEntry = DeadLetterJob.builder()
                .originalJobId(job.getId())
                .payload(job.getPayload())
                .failureReason(job.getLastError())
                .build();

        deadLetterJobRepository.save(dlqEntry);

        log.warn("Job moved to dead letter: id={}, attempts={}, lastError={}",
                job.getId(), job.getAttemptCount(), job.getLastError());
    }
}
