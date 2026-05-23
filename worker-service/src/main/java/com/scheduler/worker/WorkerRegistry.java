package com.scheduler.worker;

import com.scheduler.worker.model.Worker;
import com.scheduler.worker.model.WorkerStatus;
import com.scheduler.worker.repository.WorkerRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Self-registers this worker node in PostgreSQL on startup.
 * Deregisters (marks INACTIVE) on shutdown.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WorkerRegistry {

    private final WorkerRepository workerRepository;

    @Getter
    private UUID workerId;

    @Getter
    private String hostname;

    @PostConstruct
    public void register() {
        try {
            hostname = InetAddress.getLocalHost().getHostName() + "-" + UUID.randomUUID().toString().substring(0, 8);
        } catch (Exception e) {
            hostname = "worker-" + UUID.randomUUID().toString().substring(0, 8);
        }

        Worker worker = workerRepository.findByHostname(hostname).orElseGet(() -> Worker.builder()
                .hostname(hostname)
                .status(WorkerStatus.ACTIVE)
                .lastHeartbeat(OffsetDateTime.now())
                .build());

        worker.setStatus(WorkerStatus.ACTIVE);
        worker.setLastHeartbeat(OffsetDateTime.now());
        Worker saved = workerRepository.save(worker);
        this.workerId = saved.getId();

        log.info("Worker registered: id={}, hostname={}", workerId, hostname);
    }

    @PreDestroy
    public void deregister() {
        if (workerId != null) {
            workerRepository.findById(workerId).ifPresent(worker -> {
                worker.setStatus(WorkerStatus.INACTIVE);
                workerRepository.save(worker);
                log.info("Worker deregistered: id={}, hostname={}", workerId, hostname);
            });
        }
    }
}
