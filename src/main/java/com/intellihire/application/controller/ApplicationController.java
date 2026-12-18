package com.intellihire.application.controller;

import com.intellihire.application.dto.*;
import com.intellihire.application.entity.ApplicationStatus;
import com.intellihire.application.service.ApplicationService;
import com.intellihire.common.ApiResponse;
import com.intellihire.common.PageResponse;
import com.intellihire.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping("/jobs/{jobId}/applications")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> applyToJob(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId,
            @Valid @RequestBody(required = false) ApplyJobRequest request
    ) {
        ApplicationResponse response = applicationService.applyToJob(principal.getId(), jobId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Application submitted successfully", response));
    }

    @GetMapping("/candidates/me/applications")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ApiResponse<PageResponse<ApplicationResponse>>> listMyApplications(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(size, 100));
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.listMyApplications(principal.getId(), pageable)
        ));
    }

    @PatchMapping("/applications/{applicationId}/withdraw")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> withdrawApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Application withdrawn",
                applicationService.withdrawApplication(principal.getId(), applicationId)
        ));
    }

    @GetMapping("/applications/{applicationId}")
    public ResponseEntity<ApiResponse<ApplicationResponse>> getApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.getApplication(applicationId, principal)
        ));
    }

    @GetMapping("/recruiter/jobs/{jobId}/applicants")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> listJobApplicants(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId,
            @RequestParam(required = false) ApplicationStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.listApplicantsForJob(principal.getId(), jobId, status)
        ));
    }

    @PatchMapping("/recruiter/applications/{applicationId}/status")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId,
            @Valid @RequestBody UpdateApplicationStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Application status updated",
                applicationService.updateApplicationStatus(principal.getId(), applicationId, request.status())
        ));
    }

    @GetMapping("/recruiter/jobs/{jobId}/compare")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<CandidateComparisonResponse>> compareApplicants(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId,
            @RequestParam List<Long> applicationIds
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.compareApplicants(principal.getId(), jobId, applicationIds)
        ));
    }

    @PostMapping("/recruiter/applications/{applicationId}/feedback")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<FeedbackResponse>> addFeedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId,
            @Valid @RequestBody CreateFeedbackRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Evaluation feedback recorded",
                        applicationService.addFeedback(principal.getId(), applicationId, request)
                ));
    }

    @GetMapping("/recruiter/applications/{applicationId}/feedback")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<List<FeedbackResponse>>> listFeedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.listFeedback(principal.getId(), applicationId)
        ));
    }
}
