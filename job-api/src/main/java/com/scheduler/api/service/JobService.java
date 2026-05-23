package com.scheduler.api.service;

import com.scheduler.api.dto.CreateJobRequest;
import com.scheduler.api.dto.JobResponse;
import com.scheduler.api.model.*;
import com.scheduler.api.repository.DeadLetterJobRepository;
import com.scheduler.api.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobService {

    private final JobRepository jobRepository;
    private final DeadLetterJobRepository deadLetterJobRepository;
    private final RedisTemplate<String, String> redisTemplate;

    @Transactional
    public JobResponse createJob(CreateJobRequest request) {
        Job job = Job.builder()
                .name(request.getName())
                .payload(request.getPayload())
                .priority(request.getPriority() != null ? request.getPriority() : JobPriority.NORMAL)
                .scheduledAt(request.getScheduledAt())
                .maxAttempts(request.getMaxAttempts() > 0 ? request.getMaxAttempts() : 3)
                .status(JobStatus.PENDING)
                .build();

        Job saved = jobRepository.save(job);
        log.info("Created job: id={}, name={}, priority={}, scheduledAt={}",
                saved.getId(), saved.getName(), saved.getPriority(), saved.getScheduledAt());

        return JobResponse.fromEntity(saved);
    }

    public List<JobResponse> getAllJobs(JobStatus status, JobPriority priority) {
        List<Job> jobs;

        if (status != null && priority != null) {
            jobs = jobRepository.findByStatusAndPriority(status, priority);
        } else if (status != null) {
            jobs = jobRepository.findByStatus(status);
        } else {
            jobs = jobRepository.findAll();
        }

        return jobs.stream()
                .map(JobResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public JobResponse getJobById(UUID id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Job not found: " + id));
        return JobResponse.fromEntity(job);
    }

    @Transactional
    public void cancelJob(UUID id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Job not found: " + id));

        if (job.getStatus() != JobStatus.PENDING && job.getStatus() != JobStatus.QUEUED) {
            throw new IllegalStateException("Cannot cancel job in status: " + job.getStatus());
        }

        job.setStatus(JobStatus.DEAD);
        job.setUpdatedAt(OffsetDateTime.now());
        jobRepository.save(job);

        log.info("Cancelled job: id={}", id);
    }

    @Transactional
    public JobResponse requeueJob(UUID id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Job not found: " + id));

        if (job.getStatus() != JobStatus.DEAD) {
            throw new IllegalStateException("Only DEAD jobs can be requeued. Current status: " + job.getStatus());
        }

        job.setStatus(JobStatus.PENDING);
        job.setAttemptCount(0);
        job.setLastError(null);
        job.setNextRetryAt(null);
        job.setWorkerId(null);
        job.setStartedAt(null);
        job.setCompletedAt(null);
        job.setScheduledAt(OffsetDateTime.now());
        job.setUpdatedAt(OffsetDateTime.now());

        Job saved = jobRepository.save(job);
        log.info("Requeued dead job: id={}", id);

        return JobResponse.fromEntity(saved);
    }

    public Map<String, Long> getJobStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        for (JobStatus status : JobStatus.values()) {
            stats.put(status.name(), jobRepository.countByStatus(status));
        }
        return stats;
    }

    public Map<String, Long> getQueueDepth() {
        Map<String, Long> depths = new LinkedHashMap<>();
        for (JobPriority priority : JobPriority.values()) {
            String key = "jobs:queue:" + priority.name();
            Long size = redisTemplate.opsForZSet().zCard(key);
            depths.put(priority.name(), size != null ? size : 0L);
        }
        return depths;
    }

    public List<DeadLetterJob> getDeadLetterJobs() {
        return deadLetterJobRepository.findAll();
    }
}
