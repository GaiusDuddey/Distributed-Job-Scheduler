package com.scheduler.core;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

/**
 * Redis-based leader election using SET NX EX pattern.
 * Only one scheduler instance dispatches at a time.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LeaderElection {

    private static final String LEADER_KEY = "scheduler:leader";

    private final RedisTemplate<String, String> redisTemplate;

    private final String instanceId = UUID.randomUUID().toString();

    @Value("${scheduler.leader-ttl-seconds:30}")
    private int leaderTtlSeconds;

    /**
     * Attempts to acquire the leader lock.
     * Returns true if this instance is (or becomes) the leader.
     */
    public boolean tryAcquireLeadership() {
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(LEADER_KEY, instanceId, Duration.ofSeconds(leaderTtlSeconds));

        if (Boolean.TRUE.equals(acquired)) {
            log.debug("Acquired leadership: instanceId={}", instanceId);
            return true;
        }

        // Check if we already hold the lock
        String currentLeader = redisTemplate.opsForValue().get(LEADER_KEY);
        return instanceId.equals(currentLeader);
    }

    /**
     * Renews the leader lock if this instance holds it.
     */
    public boolean renewLeadership() {
        String currentLeader = redisTemplate.opsForValue().get(LEADER_KEY);
        if (instanceId.equals(currentLeader)) {
            redisTemplate.expire(LEADER_KEY, Duration.ofSeconds(leaderTtlSeconds));
            log.debug("Renewed leadership: instanceId={}", instanceId);
            return true;
        }
        return false;
    }

    /**
     * Releases the leader lock if this instance holds it.
     */
    public void releaseLeadership() {
        String currentLeader = redisTemplate.opsForValue().get(LEADER_KEY);
        if (instanceId.equals(currentLeader)) {
            redisTemplate.delete(LEADER_KEY);
            log.info("Released leadership: instanceId={}", instanceId);
        }
    }

    public boolean isLeader() {
        String currentLeader = redisTemplate.opsForValue().get(LEADER_KEY);
        return instanceId.equals(currentLeader);
    }

    public String getInstanceId() {
        return instanceId;
    }
}
