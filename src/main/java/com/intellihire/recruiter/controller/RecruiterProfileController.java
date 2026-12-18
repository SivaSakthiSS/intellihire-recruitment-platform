package com.intellihire.recruiter.controller;

import com.intellihire.common.ApiResponse;
import com.intellihire.company.dto.CompanyResponse;
import com.intellihire.company.dto.UpsertCompanyRequest;
import com.intellihire.recruiter.dto.RecruiterProfileResponse;
import com.intellihire.recruiter.dto.UpdateRecruiterProfileRequest;
import com.intellihire.recruiter.service.RecruiterProfileService;
import com.intellihire.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/recruiter")
@PreAuthorize("hasRole('RECRUITER')")
public class RecruiterProfileController {

    private final RecruiterProfileService recruiterProfileService;

    public RecruiterProfileController(RecruiterProfileService recruiterProfileService) {
        this.recruiterProfileService = recruiterProfileService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<RecruiterProfileResponse>> getMyProfile(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(recruiterProfileService.getMyProfile(principal.getId())));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<RecruiterProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateRecruiterProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Recruiter profile updated",
                recruiterProfileService.updateMyProfile(principal.getId(), request)
        ));
    }

    @GetMapping("/company")
    public ResponseEntity<ApiResponse<CompanyResponse>> getMyCompany(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(recruiterProfileService.getMyCompany(principal.getId())));
    }

    @PutMapping("/company")
    public ResponseEntity<ApiResponse<CompanyResponse>> upsertMyCompany(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpsertCompanyRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Company profile saved",
                recruiterProfileService.upsertMyCompany(principal.getId(), request)
        ));
    }
}
