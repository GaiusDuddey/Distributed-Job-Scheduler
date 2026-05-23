package com.scheduler.api.dto;

import com.scheduler.api.model.Job;
import com.scheduler.api.model.JobPriority;
import com.scheduler.api.model.JobStatus;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobResponse {

    private UUID id;
    private String name;
    private Map<String, Object> payload;
    private JobStatus status;
    private JobPriority priority;
    private OffsetDateTime scheduledAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime startedAt;
    private OffsetDateTime completedAt;
    private UUID workerId;
    private int attemptCount;
    private int maxAttempts;
    private String lastError;
    private OffsetDateTime nextRetryAt;

    public static JobResponse fromEntity(Job job) {
        return JobResponse.builder()
                .id(job.getId())
                .name(job.getName())
                .payload(job.getPayload())
                .status(job.getStatus())
                .priority(job.getPriority())
                .scheduledAt(job.getScheduledAt())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .startedAt(job.getStartedAt())
                .completedAt(job.getCompletedAt())
                .workerId(job.getWorkerId())
                .attemptCount(job.getAttemptCount())
                .maxAttempts(job.getMaxAttempts())
                .lastError(job.getLastError())
                .nextRetryAt(job.getNextRetryAt())
                .build();
    }
}
