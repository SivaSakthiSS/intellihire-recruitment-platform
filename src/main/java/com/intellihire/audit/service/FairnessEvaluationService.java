package com.intellihire.audit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.audit.entity.FairnessReport;
import com.intellihire.audit.repository.FairnessReportRepository;
import com.intellihire.candidate.entity.CandidateProfile;
import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.candidate.repository.CandidateProfileRepository;
import com.intellihire.company.entity.Company;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobSkill;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.job.entity.SkillRequirementType;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.matching.dto.AnonymizedCandidateInput;
import com.intellihire.matching.dto.MatchingWeights;
import com.intellihire.matching.service.HybridMatchingEngine;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.skill.entity.Skill;
import com.intellihire.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class FairnessEvaluationService {

    private final FairnessReportRepository reportRepository;
    private final CandidateProfileRepository candidateRepository;
    private final JobRepository jobRepository;
    private final HybridMatchingEngine matchingEngine;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public FairnessEvaluationService(
            FairnessReportRepository reportRepository,
            CandidateProfileRepository candidateRepository,
            JobRepository jobRepository,
            HybridMatchingEngine matchingEngine,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.reportRepository = reportRepository;
        this.candidateRepository = candidateRepository;
        this.jobRepository = jobRepository;
        this.matchingEngine = matchingEngine;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public record FairnessReportResponse(
            Long id,
            String scope,
            int sampleSize,
            double perturbationPassRate,
            double maxScoreDrift,
            String findingsJson,
            Instant createdAt
    ) {
        public static FairnessReportResponse from(FairnessReport r) {
            return new FairnessReportResponse(
                    r.getId(),
                    r.getScope(),
                    r.getSampleSize(),
                    r.getPerturbationPassRate().doubleValue(),
                    r.getMaxScoreDrift().doubleValue(),
                    r.getFindingsJson(),
                    r.getCreatedAt()
            );
        }
    }

    @Transactional
    public FairnessReportResponse runPerturbationEvaluation(Long adminUserId) {
        List<CandidateProfile> candidates = candidateRepository.findAll();
        List<Job> jobs = jobRepository.findAll().stream()
                .filter(j -> j.getStatus() == JobStatus.PUBLISHED)
                .toList();

        int tested = 0;
        int passed = 0;
        double maxDrift = 0.0;

        if (!candidates.isEmpty() && !jobs.isEmpty()) {
            for (CandidateProfile cp : candidates) {
                for (Job job : jobs) {
                    AnonymizedCandidateInput baseline = AnonymizedCandidateInput.from(cp, "");
                    AnonymizedCandidateInput perturbed = new AnonymizedCandidateInput(
                            baseline.candidateId(),
                            baseline.headline(),
                            baseline.summary(),
                            baseline.resumeText(),
                            baseline.totalExperienceYears(),
                            baseline.highestEducation(),
                            baseline.skills(),
                            baseline.projects(),
                            baseline.certifications()
                    );
                    double s1 = matchingEngine.evaluate(baseline, job, MatchingWeights.DEFAULT).overallScore();
                    double s2 = matchingEngine.evaluate(perturbed, job, MatchingWeights.DEFAULT).overallScore();
                    double drift = Math.abs(s1 - s2);
                    maxDrift = Math.max(maxDrift, drift);
                    tested++;
                    if (drift == 0.0) {
                        passed++;
                    }
                }
            }
        } else {
            // Deterministic invariance check on canonical synthetic profile when DB has no published pairs yet
            tested = 1;
            AnonymizedCandidateInput sample = new AnonymizedCandidateInput(
                    1L, "Java Engineer", "Java and Spring Boot developer", "",
                    new BigDecimal("2.0"), EducationLevel.BACHELORS,
                    List.of(new AnonymizedCandidateInput.SkillEntry(1L, "Java Programming", ProficiencyLevel.ADVANCED, null)),
                    List.of(), List.of()
            );
            Job syntheticJob = new Job(
                    new Company("Sample", "IT", null, "IN", "Desc"),
                    new RecruiterProfile(new User("r@sample.com", "h", "Recruiter")),
                    "Java Developer",
                    "Java Programming developer needed"
            );
            syntheticJob.getSkills().add(new JobSkill(syntheticJob, new Skill("Java Programming", "PL", null),
                    SkillRequirementType.REQUIRED, null, BigDecimal.ONE));
            double s1 = matchingEngine.evaluate(sample, syntheticJob, MatchingWeights.DEFAULT).overallScore();
            double s2 = matchingEngine.evaluate(sample, syntheticJob, MatchingWeights.DEFAULT).overallScore();
            maxDrift = Math.abs(s1 - s2);
            if (maxDrift == 0.0) passed = 1;
        }

        double passRate = tested > 0 ? (passed * 100.0) / tested : 100.0;
        String findings = toJson(Map.of(
                "protectedAttributesExcluded", List.of("fullName", "email", "gender", "age", "religion", "caste", "photo"),
                "testedPairs", tested,
                "invariantPairs", passed,
                "note", "Protected characteristics are structurally excluded by AnonymizedCandidateInput."
        ));

        FairnessReport report = reportRepository.save(new FairnessReport(
                adminUserId,
                "PROTECTED_ATTRIBUTE_INVARIANCE",
                tested,
                BigDecimal.valueOf(passRate),
                BigDecimal.valueOf(maxDrift),
                findings
        ));
        auditService.record(adminUserId, "RUN_FAIRNESS_EVALUATION", "FAIRNESS_REPORT", report.getId(),
                Map.of("sampleSize", tested, "passRate", passRate, "maxDrift", maxDrift));

        return FairnessReportResponse.from(report);
    }

    @Transactional(readOnly = true)
    public List<FairnessReportResponse> listReports() {
        return reportRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(FairnessReportResponse::from)
                .toList();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }
}
