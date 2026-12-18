package com.intellihire.job.dto;

import com.intellihire.job.entity.SkillRequirementType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record JobSkillRequest(
        @NotBlank(message = "Skill name is required")
        @Size(max = 120)
        String skillName,

        SkillRequirementType requirementType,

        @DecimalMin("0.0")
        @DecimalMax("30.0")
        BigDecimal minYears,

        @DecimalMin("0.1")
        @DecimalMax("5.0")
        BigDecimal weight
) {
}
