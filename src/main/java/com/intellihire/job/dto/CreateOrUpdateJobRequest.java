package com.intellihire.job.dto;

import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.job.entity.EmploymentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CreateOrUpdateJobRequest(
        @NotBlank(message = "Job title is required")
        @Size(min = 3, max = 180, message = "Title must be between 3 and 180 characters")
        String title,

        @NotBlank(message = "Job description is required")
        @Size(min = 20, max = 20000, message = "Description must be between 20 and 20000 characters")
        String description,

        @Size(max = 10000)
        String responsibilities,

        @Size(max = 100)
        String category,

        EmploymentType employmentType,

        @Size(max = 150)
        String location,

        boolean remoteAllowed,

        @DecimalMin("0.0")
        BigDecimal minExperienceYears,

        @DecimalMin("0.0")
        BigDecimal maxExperienceYears,

        EducationLevel requiredEducation,

        @DecimalMin("0.0")
        BigDecimal salaryMin,

        @DecimalMin("0.0")
        BigDecimal salaryMax,

        @Size(max = 10)
        String currency,

        Instant closesAt,

        boolean publishImmediately,

        @Valid
        List<JobSkillRequest> skills
) {
}
