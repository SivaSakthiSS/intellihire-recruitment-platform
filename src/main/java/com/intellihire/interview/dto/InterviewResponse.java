package com.intellihire.interview.dto;

import com.intellihire.interview.entity.Interview;
import com.intellihire.interview.entity.InterviewMode;
import com.intellihire.interview.entity.InterviewStatus;

import java.time.Instant;

public record InterviewResponse(
        Long id,
        Long applicationId,
        Long jobId,
        String jobTitle,
        String companyName,
        String candidateName,
        Instant scheduledAt,
        int durationMinutes,
        InterviewMode mode,
        String meetingLinkOrLocation,
        String interviewerNames,
        InterviewStatus status,
        String notes
) {
    public static InterviewResponse from(Interview i) {
        return new InterviewResponse(
                i.getId(),
                i.getApplication().getId(),
                i.getApplication().getJob().getId(),
                i.getApplication().getJob().getTitle(),
                i.getApplication().getJob().getCompany().getName(),
                i.getApplication().getCandidate().getUser().getFullName(),
                i.getScheduledAt(),
                i.getDurationMinutes(),
                i.getMode(),
                i.getMeetingLinkOrLocation(),
                i.getInterviewerNames(),
                i.getStatus(),
                i.getNotes()
        );
    }
}
