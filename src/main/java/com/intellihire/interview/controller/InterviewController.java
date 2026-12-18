package com.intellihire.interview.controller;

import com.intellihire.common.ApiResponse;
import com.intellihire.interview.dto.InterviewResponse;
import com.intellihire.interview.dto.ScheduleInterviewRequest;
import com.intellihire.interview.entity.InterviewStatus;
import com.intellihire.interview.service.InterviewService;
import com.intellihire.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    public record UpdateInterviewStatusRequest(@NotNull InterviewStatus status) {
    }

    @PostMapping("/recruiter/interviews")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<InterviewResponse>> scheduleInterview(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ScheduleInterviewRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Interview scheduled successfully",
                        interviewService.scheduleInterview(principal.getId(), request)
                ));
    }

    @PatchMapping("/recruiter/interviews/{interviewId}/status")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<InterviewResponse>> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long interviewId,
            @Valid @RequestBody UpdateInterviewStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Interview status updated",
                interviewService.updateStatus(principal.getId(), interviewId, request.status())
        ));
    }

    @GetMapping("/interviews")
    public ResponseEntity<ApiResponse<List<InterviewResponse>>> listMyInterviews(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(interviewService.listMyInterviews(principal)));
    }
}
