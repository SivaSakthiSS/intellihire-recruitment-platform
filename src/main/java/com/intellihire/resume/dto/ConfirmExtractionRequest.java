package com.intellihire.resume.dto;

import com.intellihire.candidate.entity.EducationLevel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record ConfirmExtractionRequest(
        @NotNull(message = "Skills list is required")
        List<String> confirmedSkills,

        @DecimalMin(value = "0.0")
        @DecimalMax(value = "60.0")
        BigDecimal experienceYears,

        EducationLevel highestEducation
) {
}
