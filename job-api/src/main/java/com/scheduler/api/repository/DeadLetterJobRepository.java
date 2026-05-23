package com.scheduler.api.repository;

import com.scheduler.api.model.DeadLetterJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DeadLetterJobRepository extends JpaRepository<DeadLetterJob, UUID> {

    List<DeadLetterJob> findByOriginalJobId(UUID originalJobId);
}
