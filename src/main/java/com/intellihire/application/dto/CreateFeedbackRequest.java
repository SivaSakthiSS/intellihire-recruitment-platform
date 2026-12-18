package com.intellihire.application.dto;

import com.intellihire.application.entity.FeedbackRecommendation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFeedbackRequest(
        @Min(1)
        @Max(5)
        Integer rating,

        @NotNull(message = "Recommendation is required")
        FeedbackRecommendation recommendation,

        @Size(max = 500)
        String overrideReason,

        @Size(max = 4000)
        String internalNotes
) {
}
