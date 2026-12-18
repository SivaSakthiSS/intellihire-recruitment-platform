package com.intellihire.candidate.controller;

import com.intellihire.candidate.dto.*;
import com.intellihire.candidate.service.CandidateProfileService;
import com.intellihire.common.ApiResponse;
import com.intellihire.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/candidates/me")
@PreAuthorize("hasRole('CANDIDATE')")
public class CandidateController {

    private final CandidateProfileService candidateProfileService;

    public CandidateController(CandidateProfileService candidateProfileService) {
        this.candidateProfileService = candidateProfileService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> getMyProfile(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(candidateProfileService.getMyProfile(principal.getId())));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateCandidateProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Profile updated successfully",
                candidateProfileService.updateMyProfile(principal.getId(), request)
        ));
    }

    @PostMapping("/skills")
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> addOrUpdateSkill(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CandidateSkillRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Skill saved",
                        candidateProfileService.addOrUpdateSkill(principal.getId(), request)
                ));
    }

    @DeleteMapping("/skills/{candidateSkillId}")
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> removeSkill(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long candidateSkillId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Skill removed",
                candidateProfileService.removeSkill(principal.getId(), candidateSkillId)
        ));
    }

    @PostMapping("/projects")
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> addProject(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CandidateProjectRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Project added",
                        candidateProfileService.addProject(principal.getId(), request)
                ));
    }

    @DeleteMapping("/projects/{projectId}")
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> deleteProject(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long projectId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Project removed",
                candidateProfileService.deleteProject(principal.getId(), projectId)
        ));
    }

    @PostMapping("/certifications")
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> addCertification(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CandidateCertificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Certification added",
                        candidateProfileService.addCertification(principal.getId(), request)
                ));
    }

    @DeleteMapping("/certifications/{certificationId}")
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> deleteCertification(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long certificationId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Certification removed",
                candidateProfileService.deleteCertification(principal.getId(), certificationId)
        ));
    }
}
