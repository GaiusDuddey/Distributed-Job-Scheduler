package com.scheduler.core;

import com.scheduler.core.model.Job;
import com.scheduler.core.model.JobStatus;
import com.scheduler.core.model.Worker;
import com.scheduler.core.model.WorkerStatus;
import com.scheduler.core.repository.JobRepository;
import com.scheduler.core.repository.WorkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Monitors worker heartbeats and reassigns jobs from stale/dead workers.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WorkerMonitor {

    private static final String HEARTBEAT_KEY_PREFIX = "worker:heartbeat:";

    private final WorkerRepository workerRepository;
    private final JobRepository jobRepository;
    private final RedisTemplate<String, String> redisTemplate;

    @Value("${worker.heartbeat-ttl-seconds:30}")
    private int heartbeatTtlSeconds;

    @Transactional
    public void checkWorkerHealth() {
        List<Worker> activeWorkers = workerRepository.findByStatus(WorkerStatus.ACTIVE);

        for (Worker worker : activeWorkers) {
            String heartbeatKey = HEARTBEAT_KEY_PREFIX + worker.getId().toString();
            String lastBeat = redisTemplate.opsForValue().get(heartbeatKey);

            if (lastBeat == null) {
                // No heartbeat found — check DB timestamp
                if (worker.getLastHeartbeat() != null &&
                        worker.getLastHeartbeat().isBefore(OffsetDateTime.now().minusSeconds(heartbeatTtlSeconds))) {

                    log.warn("Worker heartbeat timeout: id={}, hostname={}", worker.getId(), worker.getHostname());
                    markWorkerDead(worker);
                    reassignJobs(worker);
                }
            }
        }
    }

    private void markWorkerDead(Worker worker) {
        worker.setStatus(WorkerStatus.DEAD);
        workerRepository.save(worker);
        log.info("Marked worker as DEAD: id={}, hostname={}", worker.getId(), worker.getHostname());
    }

    private void reassignJobs(Worker worker) {
        List<Job> runningJobs = jobRepository.findByWorkerIdAndStatus(worker.getId(), JobStatus.RUNNING);

        for (Job job : runningJobs) {
            job.setStatus(JobStatus.PENDING);
            job.setWorkerId(null);
            job.setStartedAt(null);
            job.setUpdatedAt(OffsetDateTime.now());
            jobRepository.save(job);

            log.info("Reassigned job from dead worker: jobId={}, workerId={}", job.getId(), worker.getId());
        }
    }
}
