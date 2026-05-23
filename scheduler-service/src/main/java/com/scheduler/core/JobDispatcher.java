package com.scheduler.core;

import com.scheduler.core.model.Job;
import com.scheduler.core.model.JobStatus;
import com.scheduler.core.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Dispatches due jobs from PostgreSQL to Redis priority queues.
 * Jobs are enqueued into sorted sets keyed by priority tier, scored by
 * scheduled_at epoch ms.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JobDispatcher {

    private static final String QUEUE_KEY_PREFIX = "jobs:queue:";

    private final JobRepository jobRepository;
    private final RedisTemplate<String, String> redisTemplate;

    @Value("${scheduler.batch-size:100}")
    private int batchSize;

    @Transactional
    public int dispatchDueJobs() {
        OffsetDateTime now = OffsetDateTime.now();
        List<Job> dueJobs = jobRepository.findDueJobsIncludingRetries(now);

        if (dueJobs.isEmpty()) {
            return 0;
        }

        // Limit to batch size
        List<Job> batch = dueJobs.size() > batchSize ? dueJobs.subList(0, batchSize) : dueJobs;

        int dispatched = 0;
        for (Job job : batch) {
            try {
                String queueKey = QUEUE_KEY_PREFIX + job.getPriority().name();
                double score = job.getScheduledAt().toInstant().toEpochMilli();

                redisTemplate.opsForZSet().add(queueKey, job.getId().toString(), score);

                job.setStatus(JobStatus.QUEUED);
                job.setUpdatedAt(OffsetDateTime.now());
                jobRepository.save(job);

                dispatched++;
                log.debug("Dispatched job to queue: id={}, priority={}, queue={}",
                        job.getId(), job.getPriority(), queueKey);
            } catch (Exception e) {
                log.error("Failed to dispatch job: id={}", job.getId(), e);
            }
        }

        log.info("Dispatched {} jobs to Redis queues", dispatched);
        return dispatched;
    }
}
