package com.intellihire.candidate.dto;

import com.intellihire.candidate.entity.EducationLevel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateCandidateProfileRequest(
        @Size(max = 200, message = "Headline must not exceed 200 characters")
        String headline,

        @Size(max = 4000, message = "Summary must not exceed 4000 characters")
        String summary,

        @DecimalMin(value = "0.0", message = "Experience years cannot be negative")
        @DecimalMax(value = "60.0", message = "Experience years cannot exceed 60")
        BigDecimal totalExperienceYears,

        EducationLevel highestEducation,

        @Size(max = 150, message = "Location must not exceed 150 characters")
        String location,

        @Size(max = 255, message = "LinkedIn URL must not exceed 255 characters")
        String linkedinUrl,

        @Size(max = 255, message = "GitHub URL must not exceed 255 characters")
        String githubUrl
) {
}
