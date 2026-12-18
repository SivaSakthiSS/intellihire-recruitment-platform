package com.intellihire.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CandidateProjectRequest(
        @NotBlank(message = "Project title is required")
        @Size(max = 180, message = "Title must not exceed 180 characters")
        String title,

        @Size(max = 3000, message = "Description must not exceed 3000 characters")
        String description,

        @Size(max = 500, message = "Tech stack must not exceed 500 characters")
        String techStack,

        @Size(max = 255, message = "Project URL must not exceed 255 characters")
        String projectUrl,

        LocalDate startDate,
        LocalDate endDate
) {
}
