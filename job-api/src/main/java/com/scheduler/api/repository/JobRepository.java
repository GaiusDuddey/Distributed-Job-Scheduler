package com.scheduler.api.repository;

import com.scheduler.api.model.Job;
import com.scheduler.api.model.JobPriority;
import com.scheduler.api.model.JobStatus;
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

    List<Job> findByStatusAndPriority(JobStatus status, JobPriority priority);

    @Query("SELECT j FROM Job j WHERE j.status = :status AND j.scheduledAt <= :now ORDER BY j.priority DESC, j.scheduledAt ASC")
    List<Job> findDueJobs(@Param("status") JobStatus status, @Param("now") OffsetDateTime now);

    @Query("SELECT j FROM Job j WHERE j.status = 'PENDING' AND (j.scheduledAt <= :now OR (j.nextRetryAt IS NOT NULL AND j.nextRetryAt <= :now)) ORDER BY j.priority DESC, j.scheduledAt ASC")
    List<Job> findDueJobsIncludingRetries(@Param("now") OffsetDateTime now);

    List<Job> findByWorkerId(UUID workerId);

    @Query("SELECT j.status, COUNT(j) FROM Job j GROUP BY j.status")
    List<Object[]> countByStatus();

    long countByStatus(JobStatus status);
}
