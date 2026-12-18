package com.intellihire.application.dto;

import com.intellihire.application.entity.FeedbackRecommendation;
import com.intellihire.application.entity.RecruiterFeedback;

import java.time.Instant;

public record FeedbackResponse(
        Long id,
        Long applicationId,
        String recruiterName,
        Integer rating,
        FeedbackRecommendation recommendation,
        String overrideReason,
        String internalNotes,
        Instant createdAt
) {
    public static FeedbackResponse from(RecruiterFeedback fb) {
        return new FeedbackResponse(
                fb.getId(),
                fb.getApplication().getId(),
                fb.getRecruiter().getUser().getFullName(),
                fb.getRating(),
                fb.getRecommendation(),
                fb.getOverrideReason(),
                fb.getInternalNotes(),
                fb.getCreatedAt()
        );
    }
}
