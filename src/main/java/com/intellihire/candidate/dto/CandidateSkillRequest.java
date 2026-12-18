package com.intellihire.candidate.dto;

import com.intellihire.candidate.entity.ProficiencyLevel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CandidateSkillRequest(
        @NotBlank(message = "Skill name is required")
        @Size(max = 120, message = "Skill name must not exceed 120 characters")
        String skillName,

        ProficiencyLevel proficiencyLevel,

        @DecimalMin(value = "0.0", message = "Years of experience cannot be negative")
        @DecimalMax(value = "50.0", message = "Years of experience cannot exceed 50")
        BigDecimal yearsOfExperience
) {
}
