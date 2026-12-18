package com.intellihire.job.dto;

import com.intellihire.job.entity.JobStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateJobStatusRequest(
        @NotNull(message = "Target status is required")
        JobStatus status
) {
}
