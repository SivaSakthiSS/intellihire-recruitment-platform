package com.intellihire.interview.dto;

import com.intellihire.interview.entity.InterviewMode;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ScheduleInterviewRequest(
        @NotNull(message = "Application ID is required")
        Long applicationId,

        @NotNull(message = "Scheduled date/time is required")
        @Future(message = "Interview must be scheduled in the future")
        Instant scheduledAt,

        @Min(15)
        @Max(240)
        int durationMinutes,

        @NotNull(message = "Interview mode is required")
        InterviewMode mode,

        @Size(max = 500)
        String meetingLinkOrLocation,

        @Size(max = 300)
        String interviewerNames,

        @Size(max = 2000)
        String notes
) {
}
