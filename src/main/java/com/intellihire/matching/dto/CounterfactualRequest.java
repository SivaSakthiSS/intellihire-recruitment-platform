package com.intellihire.matching.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CounterfactualRequest(
        @NotNull(message = "Job ID is required")
        Long jobId,

        @NotEmpty(message = "Provide at least one skill name to simulate")
        List<String> hypotheticalSkills
) {
}
