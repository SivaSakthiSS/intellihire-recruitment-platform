package com.intellihire.resume.controller;

import com.intellihire.common.ApiResponse;
import com.intellihire.resume.dto.ConfirmExtractionRequest;
import com.intellihire.resume.dto.ResumeExtractionResponse;
import com.intellihire.resume.dto.ResumeSummaryResponse;
import com.intellihire.resume.service.ResumeService;
import com.intellihire.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/candidates/me/resumes")
@PreAuthorize("hasRole('CANDIDATE')")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ResumeExtractionResponse>> uploadResume(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestPart("file") MultipartFile file
    ) {
        ResumeExtractionResponse response = resumeService.uploadAndParse(principal.getId(), file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Resume uploaded and parsed successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ResumeSummaryResponse>>> listMyResumes(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.listMyResumes(principal.getId())));
    }

    @GetMapping("/{resumeId}/extraction")
    public ResponseEntity<ApiResponse<ResumeExtractionResponse>> getExtraction(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long resumeId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.getExtraction(principal.getId(), resumeId)));
    }

    @PutMapping("/{resumeId}/extraction")
    public ResponseEntity<ApiResponse<ResumeExtractionResponse>> confirmExtraction(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long resumeId,
            @Valid @RequestBody ConfirmExtractionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Extracted information verified and applied to profile",
                resumeService.confirmAndApplyExtraction(principal.getId(), resumeId, request)
        ));
    }

    @PatchMapping("/{resumeId}/activate")
    public ResponseEntity<ApiResponse<Void>> activateResume(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long resumeId
    ) {
        resumeService.activateResume(principal.getId(), resumeId);
        return ResponseEntity.ok(ApiResponse.ok("Active resume updated"));
    }

    @DeleteMapping("/{resumeId}")
    public ResponseEntity<ApiResponse<Void>> deleteResume(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long resumeId
    ) {
        resumeService.deleteResume(principal.getId(), resumeId);
        return ResponseEntity.ok(ApiResponse.ok("Resume deleted"));
    }
}
