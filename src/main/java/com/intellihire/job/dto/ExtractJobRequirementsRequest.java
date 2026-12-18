package com.intellihire.job.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ExtractJobRequirementsRequest(
        @Size(max = 180)
        String title,

        @NotBlank(message = "Description is required for extraction")
        @Size(min = 10, max = 20000)
        String description
) {
}
