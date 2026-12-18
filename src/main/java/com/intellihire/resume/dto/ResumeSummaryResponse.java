package com.intellihire.resume.dto;

import com.intellihire.resume.entity.ParseStatus;
import com.intellihire.resume.entity.Resume;

import java.time.Instant;

public record ResumeSummaryResponse(
        Long id,
        String fileName,
        String mimeType,
        long fileSizeBytes,
        int versionNumber,
        boolean active,
        ParseStatus parseStatus,
        Instant createdAt
) {
    public static ResumeSummaryResponse from(Resume r) {
        return new ResumeSummaryResponse(
                r.getId(),
                r.getFileName(),
                r.getMimeType(),
                r.getFileSizeBytes(),
                r.getVersionNumber(),
                r.isActive(),
                r.getParseStatus(),
                r.getCreatedAt()
        );
    }
}
