package com.intellihire.job.controller;

import com.intellihire.common.ApiResponse;
import com.intellihire.common.PageResponse;
import com.intellihire.job.dto.JobResponse;
import com.intellihire.job.entity.EmploymentType;
import com.intellihire.job.service.JobService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/jobs")
public class PublicJobController {

    private final JobService jobService;

    public PublicJobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<JobResponse>>> searchJobs(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) Boolean remoteAllowed,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "publishedAt")
        );
        return ResponseEntity.ok(ApiResponse.ok(
                jobService.searchPublishedJobs(q, category, location, employmentType, remoteAllowed, pageable)
        ));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<ApiResponse<JobResponse>> getJob(@PathVariable Long jobId) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getPublishedJob(jobId)));
    }
}
