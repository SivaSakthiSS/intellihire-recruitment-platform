package com.intellihire.recruiter.dto;

import jakarta.validation.constraints.Size;

public record UpdateRecruiterProfileRequest(
        @Size(max = 120, message = "Job title must not exceed 120 characters")
        String jobTitle,

        @Size(max = 30, message = "Phone must not exceed 30 characters")
        String phone
) {
}
