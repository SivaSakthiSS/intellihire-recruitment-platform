package com.intellihire.administration.controller;

import com.intellihire.administration.entity.PlatformSetting;
import com.intellihire.administration.service.AdminService;
import com.intellihire.analytics.service.AnalyticsService;
import com.intellihire.audit.service.AuditService;
import com.intellihire.audit.service.FairnessEvaluationService;
import com.intellihire.authentication.dto.UserSummaryResponse;
import com.intellihire.common.ApiResponse;
import com.intellihire.common.PageResponse;
import com.intellihire.company.dto.CompanyResponse;
import com.intellihire.company.entity.VerificationStatus;
import com.intellihire.job.dto.JobResponse;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.matching.dto.MatchingWeights;
import com.intellihire.matching.service.MatchingEvaluationService;
import com.intellihire.security.UserPrincipal;
import com.intellihire.skill.entity.Skill;
import com.intellihire.user.entity.AccountStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final AnalyticsService analyticsService;
    private final AuditService auditService;
    private final FairnessEvaluationService fairnessService;
    private final MatchingEvaluationService evaluationService;

    public AdminController(
            AdminService adminService,
            AnalyticsService analyticsService,
            AuditService auditService,
            FairnessEvaluationService fairnessService,
            MatchingEvaluationService evaluationService
    ) {
        this.adminService = adminService;
        this.analyticsService = analyticsService;
        this.auditService = auditService;
        this.fairnessService = fairnessService;
        this.evaluationService = evaluationService;
    }

    public record UpdateUserStatusRequest(@NotNull AccountStatus status) {}
    public record VerifyCompanyRequest(@NotNull VerificationStatus status) {}
    public record ModerateJobRequest(@NotNull JobStatus status, String moderationNote) {}
    public record CreateSkillRequest(@NotBlank String canonicalName, @NotBlank String category, String description) {}
    public record AddSynonymRequest(@NotBlank String synonym) {}

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AnalyticsService.AdminOverviewResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getAdminOverview()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<UserSummaryResponse>>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(PageRequest.of(page, Math.min(size, 100)))));
    }

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> updateUserStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "User status updated",
                adminService.updateUserStatus(principal.getId(), userId, request.status())
        ));
    }

    @GetMapping("/companies")
    public ResponseEntity<ApiResponse<PageResponse<CompanyResponse>>> listCompanies(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listCompanies(PageRequest.of(page, Math.min(size, 100)))));
    }

    @PatchMapping("/companies/{companyId}/verify")
    public ResponseEntity<ApiResponse<CompanyResponse>> verifyCompany(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long companyId,
            @Valid @RequestBody VerifyCompanyRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Company verification updated",
                adminService.verifyCompany(principal.getId(), companyId, request.status())
        ));
    }

    @GetMapping("/jobs")
    public ResponseEntity<ApiResponse<PageResponse<JobResponse>>> listJobs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listJobs(PageRequest.of(page, Math.min(size, 100)))));
    }

    @PatchMapping("/jobs/{jobId}/moderate")
    public ResponseEntity<ApiResponse<JobResponse>> moderateJob(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId,
            @Valid @RequestBody ModerateJobRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Job moderation updated",
                adminService.moderateJob(principal.getId(), jobId, request.status(), request.moderationNote())
        ));
    }

    @PostMapping("/skills")
    public ResponseEntity<ApiResponse<Skill>> createSkill(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateSkillRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Skill created",
                        adminService.createSkill(principal.getId(), request.canonicalName(), request.category(), request.description())
                ));
    }

    @PostMapping("/skills/{skillId}/synonyms")
    public ResponseEntity<ApiResponse<Void>> addSynonym(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long skillId,
            @Valid @RequestBody AddSynonymRequest request
    ) {
        adminService.addSkillSynonym(principal.getId(), skillId, request.synonym());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Synonym added"));
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<List<PlatformSetting>>> listSettings() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listSettings()));
    }

    @PutMapping("/settings/matching-weights")
    public ResponseEntity<ApiResponse<MatchingWeights>> updateMatchingWeights(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody MatchingWeights weights
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Matching weights updated",
                adminService.updateMatchingWeights(principal.getId(), weights)
        ));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<PageResponse<AuditService.AuditLogResponse>>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(auditService.listLogs(PageRequest.of(page, Math.min(size, 100)))));
    }

    @PostMapping("/fairness-reports/run")
    public ResponseEntity<ApiResponse<FairnessEvaluationService.FairnessReportResponse>> runFairness(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Fairness evaluation completed",
                        fairnessService.runPerturbationEvaluation(principal.getId())
                ));
    }

    @GetMapping("/fairness-reports")
    public ResponseEntity<ApiResponse<List<FairnessEvaluationService.FairnessReportResponse>>> listFairnessReports() {
        return ResponseEntity.ok(ApiResponse.ok(fairnessService.listReports()));
    }

    @PostMapping("/evaluation/run")
    public ResponseEntity<ApiResponse<MatchingEvaluationService.EvaluationReport>> runBenchmark(
            @RequestParam(defaultValue = "3") int k
    ) {
        return ResponseEntity.ok(ApiResponse.ok(evaluationService.runCuratedBenchmark(k)));
    }
}
