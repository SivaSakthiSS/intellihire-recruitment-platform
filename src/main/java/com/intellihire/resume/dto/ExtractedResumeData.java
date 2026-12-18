package com.intellihire.resume.dto;

import com.intellihire.candidate.entity.EducationLevel;

import java.math.BigDecimal;
import java.util.List;

public record ExtractedResumeData(
        List<ExtractedSkill> skills,
        BigDecimal estimatedExperienceYears,
        EducationLevel detectedEducation,
        List<String> detectedCertifications,
        int tokenCount
) {
    public record ExtractedSkill(
            Long skillId,
            String canonicalName,
            String category,
            String matchedTerm,
            double confidence
    ) {
    }
}
