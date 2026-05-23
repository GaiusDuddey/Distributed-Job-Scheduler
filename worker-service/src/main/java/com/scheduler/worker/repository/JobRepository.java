package com.scheduler.worker.repository;

import com.scheduler.worker.model.Job;
import com.scheduler.worker.model.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<Job, UUID> {
}
