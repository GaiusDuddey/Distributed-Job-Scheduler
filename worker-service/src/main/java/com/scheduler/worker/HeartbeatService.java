package com.scheduler.worker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;

import com.scheduler.worker.repository.WorkerRepository;

/**
 * Sends periodic heartbeats to Redis so the scheduler knows this worker is
 * alive.
 * Also updates the last_heartbeat timestamp in PostgreSQL.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class HeartbeatService {

    private static final String HEARTBEAT_KEY_PREFIX = "worker:heartbeat:";

    private final RedisTemplate<String, String> redisTemplate;
    private final WorkerRegistry workerRegistry;
    private final WorkerRepository workerRepository;

    @Value("${worker.heartbeat-ttl-seconds:30}")
    private int heartbeatTtlSeconds;

    @Scheduled(fixedDelayString = "${worker.heartbeat-interval-ms:10000}")
    public void sendHeartbeat() {
        if (workerRegistry.getWorkerId() == null) {
            return;
        }

        String key = HEARTBEAT_KEY_PREFIX + workerRegistry.getWorkerId().toString();
        String timestamp = String.valueOf(System.currentTimeMillis());

        redisTemplate.opsForValue().set(key, timestamp, Duration.ofSeconds(heartbeatTtlSeconds));

        // Also update DB
        workerRepository.findById(workerRegistry.getWorkerId()).ifPresent(worker -> {
            worker.setLastHeartbeat(OffsetDateTime.now());
            workerRepository.save(worker);
        });

        log.debug("Heartbeat sent: workerId={}, key={}", workerRegistry.getWorkerId(), key);
    }
}
