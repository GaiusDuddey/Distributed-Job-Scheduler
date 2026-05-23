package com.scheduler.core.repository;

import com.scheduler.core.model.Worker;
import com.scheduler.core.model.WorkerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WorkerRepository extends JpaRepository<Worker, UUID> {

    List<Worker> findByStatus(WorkerStatus status);
}
