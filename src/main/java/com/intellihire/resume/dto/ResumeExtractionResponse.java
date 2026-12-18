package com.intellihire.resume.dto;

import com.intellihire.resume.entity.ParseStatus;

public record ResumeExtractionResponse(
        Long resumeId,
        String fileName,
        ParseStatus parseStatus,
        boolean verifiedByCandidate,
        String rawTextPreview,
        ExtractedResumeData extractedData,
        ConfirmExtractionRequest correctedData
) {
}
