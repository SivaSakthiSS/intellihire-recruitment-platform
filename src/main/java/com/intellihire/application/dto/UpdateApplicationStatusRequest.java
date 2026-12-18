package com.intellihire.application.dto;

import com.intellihire.application.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateApplicationStatusRequest(
        @NotNull(message = "Target status is required")
        ApplicationStatus status
) {
}
