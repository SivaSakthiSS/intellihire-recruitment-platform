package com.intellihire.application.dto;

import jakarta.validation.constraints.Size;

public record ApplyJobRequest(
        Long resumeId,

        @Size(max = 3000, message = "Cover note must not exceed 3000 characters")
        String coverNote
) {
}
