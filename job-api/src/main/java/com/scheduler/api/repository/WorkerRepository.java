package com.scheduler.api.repository;

import com.scheduler.api.model.Worker;
import com.scheduler.api.model.WorkerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkerRepository extends JpaRepository<Worker, UUID> {

    List<Worker> findByStatus(WorkerStatus status);

    Optional<Worker> findByHostname(String hostname);
}
