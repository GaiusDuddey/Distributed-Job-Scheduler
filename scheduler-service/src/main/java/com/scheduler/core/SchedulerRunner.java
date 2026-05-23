package com.scheduler.core;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Main scheduling loop. Runs periodically, acquires leadership, and dispatches
 * due jobs.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SchedulerRunner {

    private final LeaderElection leaderElection;
    private final JobDispatcher jobDispatcher;
    private final WorkerMonitor workerMonitor;

    @Value("${scheduler.poll-interval-ms:5000}")
    private long pollIntervalMs;

    /**
     * Polling loop — runs every N milliseconds.
     * Only the leader instance performs dispatching.
     */
    @Scheduled(fixedDelayString = "${scheduler.poll-interval-ms:5000}")
    public void poll() {
        if (!leaderElection.tryAcquireLeadership()) {
            log.debug("Not the leader, skipping poll cycle");
            return;
        }

        try {
            // Renew leadership
            leaderElection.renewLeadership();

            // Dispatch due jobs
            int dispatched = jobDispatcher.dispatchDueJobs();
            if (dispatched > 0) {
                log.info("Poll cycle complete: dispatched {} jobs", dispatched);
            }

            // Monitor worker health and reassign stale jobs
            workerMonitor.checkWorkerHealth();

        } catch (Exception e) {
            log.error("Error during poll cycle", e);
        }
    }
}
