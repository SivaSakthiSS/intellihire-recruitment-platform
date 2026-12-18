package com.intellihire.matching.controller;

import com.intellihire.common.ApiResponse;
import com.intellihire.matching.dto.CounterfactualRequest;
import com.intellihire.matching.dto.CounterfactualResponse;
import com.intellihire.matching.dto.MatchResultResponse;
import com.intellihire.matching.service.MatchingService;
import com.intellihire.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/matching")
public class MatchingController {

    private final MatchingService matchingService;

    public MatchingController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @GetMapping("/jobs/{jobId}/preview")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ApiResponse<MatchResultResponse>> previewMatch(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                matchingService.previewMatchForCandidate(principal.getId(), jobId)
        ));
    }

    @PostMapping("/counterfactual")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ApiResponse<CounterfactualResponse>> simulateCounterfactual(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CounterfactualRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                matchingService.simulateCounterfactual(principal.getId(), request)
        ));
    }

    @GetMapping("/results/{matchId}")
    public ResponseEntity<ApiResponse<MatchResultResponse>> getMatchResult(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long matchId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(matchingService.getMatchResult(matchId, principal)));
    }

    @GetMapping("/jobs/{jobId}/ranked-candidates")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<List<MatchResultResponse>>> getRankedCandidates(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                matchingService.getRankedCandidatesForJob(principal.getId(), jobId)
        ));
    }
}
