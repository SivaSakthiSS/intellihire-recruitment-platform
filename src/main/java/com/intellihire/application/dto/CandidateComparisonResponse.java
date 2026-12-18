package com.intellihire.application.dto;

import com.intellihire.application.entity.ApplicationStatus;
import com.intellihire.candidate.entity.EducationLevel;

import java.math.BigDecimal;
import java.util.List;

public record CandidateComparisonResponse(
        Long jobId,
        String jobTitle,
        List<ComparedCandidate> candidates
) {
    public record ComparedCandidate(
            Long applicationId,
            Long candidateId,
            String candidateName,
            ApplicationStatus status,
            BigDecimal experienceYears,
            EducationLevel highestEducation,
            double overallScore,
            double skillScore,
            double semanticScore,
            double experienceScore,
            double educationScore,
            double projectCertScore,
            List<String> matchedRequiredSkills,
            List<String> missingRequiredSkills
    ) {
    }
}
