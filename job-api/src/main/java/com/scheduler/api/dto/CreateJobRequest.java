package com.scheduler.api.dto;

import com.scheduler.api.model.JobPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateJobRequest {

    @NotBlank(message = "Job name is required")
    private String name;

    private Map<String, Object> payload;

    @Builder.Default
    private JobPriority priority = JobPriority.NORMAL;

    @NotNull(message = "Scheduled time is required")
    private OffsetDateTime scheduledAt;

    @Builder.Default
    private int maxAttempts = 3;
}
