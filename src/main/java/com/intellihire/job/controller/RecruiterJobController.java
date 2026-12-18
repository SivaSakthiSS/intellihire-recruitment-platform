package com.intellihire.job.controller;

import com.intellihire.common.ApiResponse;
import com.intellihire.common.PageResponse;
import com.intellihire.job.dto.*;
import com.intellihire.job.service.JobRequirementExtractor;
import com.intellihire.job.service.JobService;
import com.intellihire.resume.dto.ExtractedResumeData;
import com.intellihire.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/recruiter/jobs")
@PreAuthorize("hasRole('RECRUITER')")
public class RecruiterJobController {

    private final JobService jobService;
    private final JobRequirementExtractor requirementExtractor;

    public RecruiterJobController(JobService jobService, JobRequirementExtractor requirementExtractor) {
        this.jobService = jobService;
        this.requirementExtractor = requirementExtractor;
    }

    @PostMapping("/extract-requirements")
    public ResponseEntity<ApiResponse<ExtractedResumeData>> extractRequirements(
            @Valid @RequestBody ExtractJobRequirementsRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                requirementExtractor.extractFromDescription(request.title(), request.description())
        ));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<JobResponse>> createJob(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateOrUpdateJobRequest request
    ) {
        JobResponse created = jobService.createJob(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job created successfully", created));
    }

    @PutMapping("/{jobId}")
    public ResponseEntity<ApiResponse<JobResponse>> updateJob(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId,
            @Valid @RequestBody CreateOrUpdateJobRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Job updated successfully",
                jobService.updateJob(principal.getId(), jobId, request)
        ));
    }

    @PatchMapping("/{jobId}/status")
    public ResponseEntity<ApiResponse<JobResponse>> updateJobStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId,
            @Valid @RequestBody UpdateJobStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Job status updated",
                jobService.updateJobStatus(principal.getId(), jobId, request.status())
        ));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<JobResponse>>> listMyJobs(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(size, 100));
        return ResponseEntity.ok(ApiResponse.ok(jobService.listRecruiterJobs(principal.getId(), pageable)));
    }
}
