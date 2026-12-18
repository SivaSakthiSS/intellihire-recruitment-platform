package com.intellihire.matching.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellihire.administration.entity.PlatformSetting;
import com.intellihire.administration.repository.PlatformSettingRepository;
import com.intellihire.candidate.entity.CandidateProfile;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.candidate.service.CandidateProfileService;
import com.intellihire.exception.BusinessException;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.explanation.entity.MatchExplanation;
import com.intellihire.explanation.entity.MatchResult;
import com.intellihire.explanation.repository.MatchResultRepository;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.matching.dto.*;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.recruiter.service.RecruiterProfileService;
import com.intellihire.resume.entity.Resume;
import com.intellihire.resume.entity.ResumeExtraction;
import com.intellihire.resume.repository.ResumeExtractionRepository;
import com.intellihire.resume.repository.ResumeRepository;
import com.intellihire.security.UserPrincipal;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.entity.SkillSynonym;
import com.intellihire.skill.repository.SkillRepository;
import com.intellihire.skill.repository.SkillSynonymRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class MatchingService {

    private final HybridMatchingEngine matchingEngine;
    private final MatchResultRepository matchResultRepository;
    private final JobRepository jobRepository;
    private final CandidateProfileService candidateProfileService;
    private final RecruiterProfileService recruiterProfileService;
    private final ResumeRepository resumeRepository;
    private final ResumeExtractionRepository extractionRepository;
    private final PlatformSettingRepository settingRepository;
    private final SkillRepository skillRepository;
    private final SkillSynonymRepository skillSynonymRepository;
    private final ObjectMapper objectMapper;

    public MatchingService(
            HybridMatchingEngine matchingEngine,
            MatchResultRepository matchResultRepository,
            JobRepository jobRepository,
            CandidateProfileService candidateProfileService,
            RecruiterProfileService recruiterProfileService,
            ResumeRepository resumeRepository,
            ResumeExtractionRepository extractionRepository,
            PlatformSettingRepository settingRepository,
            SkillRepository skillRepository,
            SkillSynonymRepository skillSynonymRepository,
            ObjectMapper objectMapper
    ) {
        this.matchingEngine = matchingEngine;
        this.matchResultRepository = matchResultRepository;
        this.jobRepository = jobRepository;
        this.candidateProfileService = candidateProfileService;
        this.recruiterProfileService = recruiterProfileService;
        this.resumeRepository = resumeRepository;
        this.extractionRepository = extractionRepository;
        this.settingRepository = settingRepository;
        this.skillRepository = skillRepository;
        this.skillSynonymRepository = skillSynonymRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public MatchResultResponse previewMatchForCandidate(Long candidateUserId, Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new BusinessException("Job is not published", HttpStatus.NOT_FOUND);
        }

        CandidateProfile profile = candidateProfileService.getOrCreateProfileEntity(candidateUserId);
        AnonymizedCandidateInput input = buildAnonymizedInput(profile);
        MatchComputationResult computed = matchingEngine.evaluate(input, job, loadConfiguredWeights());
        return toResponse(null, job, profile.getId(), computed, Instant.now());
    }

    @Transactional
    public MatchResult computeAndPersistForApplication(Job job, CandidateProfile profile, Long applicationId) {
        AnonymizedCandidateInput input = buildAnonymizedInput(profile);
        MatchComputationResult computed = matchingEngine.evaluate(input, job, loadConfiguredWeights());

        MatchResult result = new MatchResult(
                job,
                profile,
                applicationId,
                BigDecimal.valueOf(computed.overallScore()),
                BigDecimal.valueOf(computed.semanticScore()),
                BigDecimal.valueOf(computed.skillScore()),
                BigDecimal.valueOf(computed.experienceScore()),
                BigDecimal.valueOf(computed.educationScore()),
                BigDecimal.valueOf(computed.projectCertScore()),
                computed.algorithmVersion(),
                toJson(computed.weights()),
                computed.processingTimeMs()
        );

        MatchExplanation explanation = new MatchExplanation(
                result,
                toJson(computed.matchedRequiredSkills()),
                toJson(computed.matchedPreferredSkills()),
                toJson(computed.missingRequiredSkills()),
                toJson(computed.missingPreferredSkills()),
                toJson(computed.positiveReasons()),
                toJson(computed.improvementAreas()),
                computed.summaryText()
        );
        result.setExplanation(explanation);
        return matchResultRepository.save(result);
    }

    @Transactional(readOnly = true)
    public MatchResultResponse getMatchResult(Long matchId, UserPrincipal principal) {
        MatchResult result = matchResultRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("MatchResult", matchId));

        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            boolean isOwnerCandidate = result.getCandidate().getUser().getId().equals(principal.getId());
            boolean isOwnerRecruiter = result.getJob().getRecruiter().getUser().getId().equals(principal.getId());
            if (!isOwnerCandidate && !isOwnerRecruiter) {
                throw new BusinessException("You do not have permission to view this match result", HttpStatus.FORBIDDEN);
            }
        }
        return toResponse(result);
    }

    @Transactional(readOnly = true)
    public List<MatchResultResponse> getRankedCandidatesForJob(Long recruiterUserId, Long jobId) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        Job job = jobRepository.findByIdAndRecruiterId(jobId, recruiter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));
        return matchResultRepository.findByJobIdOrderByOverallScoreDesc(job.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CounterfactualResponse simulateCounterfactual(Long candidateUserId, CounterfactualRequest request) {
        Job job = jobRepository.findById(request.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job", request.jobId()));
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new BusinessException("Job is not published", HttpStatus.NOT_FOUND);
        }

        CandidateProfile profile = candidateProfileService.getOrCreateProfileEntity(candidateUserId);
        AnonymizedCandidateInput baselineInput = buildAnonymizedInput(profile);
        MatchingWeights weights = loadConfiguredWeights();

        MatchComputationResult baseline = matchingEngine.evaluate(baselineInput, job, weights);

        List<AnonymizedCandidateInput.SkillEntry> augmentedSkills = new ArrayList<>(baselineInput.skills());
        Set<Long> existingSkillIds = new HashSet<>();
        for (AnonymizedCandidateInput.SkillEntry s : augmentedSkills) {
            existingSkillIds.add(s.skillId());
        }

        List<String> addedNames = new ArrayList<>();
        for (String rawName : request.hypotheticalSkills()) {
            if (rawName == null || rawName.isBlank()) continue;
            resolveSkill(rawName.trim()).ifPresent(skill -> {
                if (existingSkillIds.add(skill.getId())) {
                    augmentedSkills.add(new AnonymizedCandidateInput.SkillEntry(
                            skill.getId(),
                            skill.getCanonicalName(),
                            ProficiencyLevel.INTERMEDIATE,
                            null
                    ));
                    addedNames.add(skill.getCanonicalName());
                }
            });
        }

        AnonymizedCandidateInput simulatedInput = new AnonymizedCandidateInput(
                baselineInput.candidateId(),
                baselineInput.headline(),
                baselineInput.summary(),
                baselineInput.resumeText(),
                baselineInput.totalExperienceYears(),
                baselineInput.highestEducation(),
                augmentedSkills,
                baselineInput.projects(),
                baselineInput.certifications()
        );

        MatchComputationResult projected = matchingEngine.evaluate(simulatedInput, job, weights);
        double delta = BigDecimal.valueOf(projected.overallScore() - baseline.overallScore())
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();

        return new CounterfactualResponse(
                job.getId(),
                baseline.overallScore(),
                projected.overallScore(),
                delta,
                baseline.skillScore(),
                projected.skillScore(),
                addedNames,
                projected.missingRequiredSkills(),
                "Counterfactual simulation is an educational estimate showing how verified skills affect compatibility; adding a skill does not guarantee hiring."
        );
    }

    public MatchingWeights loadConfiguredWeights() {
        double semantic = getSettingDouble("matching.weight.semantic", 0.30);
        double skill = getSettingDouble("matching.weight.skill", 0.35);
        double exp = getSettingDouble("matching.weight.experience", 0.15);
        double edu = getSettingDouble("matching.weight.education", 0.10);
        double projCert = getSettingDouble("matching.weight.project_cert", 0.10);
        try {
            return new MatchingWeights(semantic, skill, exp, edu, projCert);
        } catch (BusinessException ex) {
            return MatchingWeights.DEFAULT;
        }
    }

    private AnonymizedCandidateInput buildAnonymizedInput(CandidateProfile profile) {
        String activeResumeText = resumeRepository.findByCandidateIdAndActiveTrue(profile.getId())
                .flatMap(r -> extractionRepository.findByResumeId(r.getId()))
                .map(ResumeExtraction::getRawText)
                .orElse("");
        return AnonymizedCandidateInput.from(profile, activeResumeText);
    }

    private Optional<Skill> resolveSkill(String rawName) {
        return skillRepository.findByCanonicalNameIgnoreCase(rawName)
                .or(() -> skillSynonymRepository.findBySynonymIgnoreCase(rawName).map(SkillSynonym::getSkill));
    }

    private double getSettingDouble(String key, double fallback) {
        return settingRepository.findById(key)
                .map(PlatformSetting::getSettingValue)
                .map(val -> {
                    try {
                        return Double.parseDouble(val);
                    } catch (NumberFormatException ex) {
                        return fallback;
                    }
                })
                .orElse(fallback);
    }

    public MatchResultResponse toResponse(MatchResult mr) {
        MatchExplanation exp = mr.getExplanation();
        MatchingWeights weights = fromJson(mr.getWeightsSnapshotJson(), new TypeReference<>() {});
        List<String> matchedReq = exp != null ? fromJson(exp.getMatchedRequiredSkillsJson(), new TypeReference<>() {}) : List.of();
        List<String> matchedPref = exp != null ? fromJson(exp.getMatchedPreferredSkillsJson(), new TypeReference<>() {}) : List.of();
        List<String> missingReq = exp != null ? fromJson(exp.getMissingRequiredSkillsJson(), new TypeReference<>() {}) : List.of();
        List<String> missingPref = exp != null ? fromJson(exp.getMissingPreferredSkillsJson(), new TypeReference<>() {}) : List.of();
        List<String> pos = exp != null ? fromJson(exp.getPositiveReasonsJson(), new TypeReference<>() {}) : List.of();
        List<String> imp = exp != null ? fromJson(exp.getImprovementAreasJson(), new TypeReference<>() {}) : List.of();
        String summary = exp != null ? exp.getSummaryText() : "";

        return new MatchResultResponse(
                mr.getId(),
                mr.getJob().getId(),
                mr.getJob().getTitle(),
                mr.getCandidate().getId(),
                mr.getOverallScore().doubleValue(),
                mr.getSemanticScore().doubleValue(),
                mr.getSkillScore().doubleValue(),
                mr.getExperienceScore().doubleValue(),
                mr.getEducationScore().doubleValue(),
                mr.getProjectCertScore().doubleValue(),
                mr.getAlgorithmVersion(),
                weights,
                mr.getProcessingTimeMs(),
                matchedReq,
                matchedPref,
                missingReq,
                missingPref,
                pos,
                imp,
                summary,
                HybridMatchingEngine.DISCLAIMER,
                mr.getCreatedAt()
        );
    }

    private MatchResultResponse toResponse(
            Long matchId,
            Job job,
            Long candidateId,
            MatchComputationResult c,
            Instant evaluatedAt
    ) {
        return new MatchResultResponse(
                matchId,
                job.getId(),
                job.getTitle(),
                candidateId,
                c.overallScore(),
                c.semanticScore(),
                c.skillScore(),
                c.experienceScore(),
                c.educationScore(),
                c.projectCertScore(),
                c.algorithmVersion(),
                c.weights(),
                c.processingTimeMs(),
                c.matchedRequiredSkills(),
                c.matchedPreferredSkills(),
                c.missingRequiredSkills(),
                c.missingPreferredSkills(),
                c.positiveReasons(),
                c.improvementAreas(),
                c.summaryText(),
                HybridMatchingEngine.DISCLAIMER,
                evaluatedAt
        );
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize match JSON", ex);
        }
    }

    private <T> T fromJson(String json, TypeReference<T> ref) {
        try {
            String normalized = json;
            if (normalized != null && normalized.startsWith("\"")) {
                normalized = objectMapper.readValue(normalized, String.class);
            }
            return objectMapper.readValue(normalized, ref);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize match JSON", ex);
        }
    }
}
