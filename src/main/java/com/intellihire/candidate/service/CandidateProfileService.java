package com.intellihire.candidate.service;

import com.intellihire.candidate.dto.*;
import com.intellihire.candidate.entity.*;
import com.intellihire.candidate.repository.*;
import com.intellihire.exception.BusinessException;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.service.SkillTaxonomyService;
import com.intellihire.user.entity.User;
import com.intellihire.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CandidateProfileService {

    private final CandidateProfileRepository profileRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final CandidateProjectRepository projectRepository;
    private final CandidateCertificationRepository certificationRepository;
    private final SkillTaxonomyService skillTaxonomyService;
    private final UserRepository userRepository;

    public CandidateProfileService(
            CandidateProfileRepository profileRepository,
            CandidateSkillRepository candidateSkillRepository,
            CandidateProjectRepository projectRepository,
            CandidateCertificationRepository certificationRepository,
            SkillTaxonomyService skillTaxonomyService,
            UserRepository userRepository
    ) {
        this.profileRepository = profileRepository;
        this.candidateSkillRepository = candidateSkillRepository;
        this.projectRepository = projectRepository;
        this.certificationRepository = certificationRepository;
        this.skillTaxonomyService = skillTaxonomyService;
        this.userRepository = userRepository;
    }

    @Transactional
    public CandidateProfileResponse getMyProfile(Long userId) {
        CandidateProfile profile = getOrCreateProfileEntity(userId);
        return CandidateProfileResponse.from(profile);
    }

    @Transactional
    public CandidateProfileResponse updateMyProfile(Long userId, UpdateCandidateProfileRequest request) {
        CandidateProfile profile = getOrCreateProfileEntity(userId);
        profile.setHeadline(trimToNull(request.headline()));
        profile.setSummary(trimToNull(request.summary()));
        if (request.totalExperienceYears() != null) {
            profile.setTotalExperienceYears(request.totalExperienceYears());
        }
        profile.setHighestEducation(request.highestEducation());
        profile.setLocation(trimToNull(request.location()));
        profile.setLinkedinUrl(trimToNull(request.linkedinUrl()));
        profile.setGithubUrl(trimToNull(request.githubUrl()));

        recalculateCompleteness(profile);
        return CandidateProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional
    public CandidateProfileResponse addOrUpdateSkill(Long userId, CandidateSkillRequest request) {
        CandidateProfile profile = getOrCreateProfileEntity(userId);
        Skill skill = skillTaxonomyService.resolveOrCreate(request.skillName());

        CandidateSkill candidateSkill = candidateSkillRepository
                .findByCandidateIdAndSkillId(profile.getId(), skill.getId())
                .orElse(null);

        if (candidateSkill == null) {
            candidateSkill = new CandidateSkill(
                    profile,
                    skill,
                    request.proficiencyLevel(),
                    request.yearsOfExperience(),
                    SkillSource.MANUAL,
                    null
            );
            profile.getSkills().add(candidateSkill);
        } else {
            if (request.proficiencyLevel() != null) {
                candidateSkill.setProficiencyLevel(request.proficiencyLevel());
            }
            candidateSkill.setYearsOfExperience(request.yearsOfExperience());
        }

        recalculateCompleteness(profile);
        return CandidateProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional
    public CandidateProfileResponse removeSkill(Long userId, Long candidateSkillId) {
        CandidateProfile profile = getOrCreateProfileEntity(userId);
        boolean removed = profile.getSkills().removeIf(cs -> cs.getId().equals(candidateSkillId));
        if (!removed) {
            throw new ResourceNotFoundException("CandidateSkill", candidateSkillId);
        }
        recalculateCompleteness(profile);
        return CandidateProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional
    public CandidateProfileResponse addProject(Long userId, CandidateProjectRequest request) {
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new BusinessException("Project end date cannot be before start date");
        }
        CandidateProfile profile = getOrCreateProfileEntity(userId);
        CandidateProject project = new CandidateProject(
                profile,
                request.title().trim(),
                trimToNull(request.description()),
                trimToNull(request.techStack()),
                trimToNull(request.projectUrl()),
                request.startDate(),
                request.endDate()
        );
        profile.getProjects().add(project);
        recalculateCompleteness(profile);
        return CandidateProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional
    public CandidateProfileResponse deleteProject(Long userId, Long projectId) {
        CandidateProfile profile = getOrCreateProfileEntity(userId);
        CandidateProject project = projectRepository.findByIdAndCandidateId(projectId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CandidateProject", projectId));
        profile.getProjects().remove(project);
        recalculateCompleteness(profile);
        return CandidateProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional
    public CandidateProfileResponse addCertification(Long userId, CandidateCertificationRequest request) {
        if (request.issueDate() != null && request.expiryDate() != null
                && request.expiryDate().isBefore(request.issueDate())) {
            throw new BusinessException("Certification expiry date cannot be before issue date");
        }
        CandidateProfile profile = getOrCreateProfileEntity(userId);
        CandidateCertification cert = new CandidateCertification(
                profile,
                request.name().trim(),
                request.issuingOrg().trim(),
                request.issueDate(),
                request.expiryDate(),
                trimToNull(request.credentialId())
        );
        profile.getCertifications().add(cert);
        recalculateCompleteness(profile);
        return CandidateProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional
    public CandidateProfileResponse deleteCertification(Long userId, Long certificationId) {
        CandidateProfile profile = getOrCreateProfileEntity(userId);
        CandidateCertification cert = certificationRepository.findByIdAndCandidateId(certificationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CandidateCertification", certificationId));
        profile.getCertifications().remove(cert);
        recalculateCompleteness(profile);
        return CandidateProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional
    public CandidateProfile getOrCreateProfileEntity(Long userId) {
        return profileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
                    return profileRepository.save(new CandidateProfile(user));
                });
    }

    public void recalculateCompleteness(CandidateProfile profile) {
        int score = 0;
        if (StringUtils.hasText(profile.getHeadline())) score += 15;
        if (StringUtils.hasText(profile.getSummary())) score += 15;
        if (profile.getTotalExperienceYears() != null && profile.getTotalExperienceYears().doubleValue() > 0) score += 10;
        if (profile.getHighestEducation() != null) score += 10;
        if (StringUtils.hasText(profile.getLocation())) score += 10;
        if (!profile.getSkills().isEmpty()) score += 20;
        if (!profile.getProjects().isEmpty() || !profile.getCertifications().isEmpty()) score += 10;
        if (StringUtils.hasText(profile.getLinkedinUrl()) || StringUtils.hasText(profile.getGithubUrl())) score += 10;
        profile.setCompletenessScore(Math.min(score, 100));
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
