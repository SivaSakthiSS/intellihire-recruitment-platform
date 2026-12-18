package com.intellihire.application.dto;

import com.intellihire.application.entity.ApplicationStatus;
import com.intellihire.matching.dto.MatchResultResponse;

import java.time.Instant;

public record ApplicationResponse(
        Long id,
        Long jobId,
        String jobTitle,
        String companyName,
        Long candidateId,
        String candidateName,
        String candidateHeadline,
        Long resumeId,
        ApplicationStatus status,
        String coverNote,
        Instant appliedAt,
        Instant updatedAt,
        MatchResultResponse matchResult
) {
}
