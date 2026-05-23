package com.scheduler.core.repository;

import com.scheduler.core.model.Job;
import com.scheduler.core.model.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<Job, UUID> {

    List<Job> findByStatus(JobStatus status);

    @Query("SELECT j FROM Job j WHERE j.status = 'PENDING' AND (j.scheduledAt <= :now OR (j.nextRetryAt IS NOT NULL AND j.nextRetryAt <= :now)) ORDER BY j.priority DESC, j.scheduledAt ASC")
    List<Job> findDueJobsIncludingRetries(@Param("now") OffsetDateTime now);

    List<Job> findByWorkerIdAndStatus(UUID workerId, JobStatus status);
}
