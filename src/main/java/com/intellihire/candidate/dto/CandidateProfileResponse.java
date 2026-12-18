package com.intellihire.candidate.dto;

import com.intellihire.candidate.entity.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record CandidateProfileResponse(
        Long id,
        Long userId,
        String fullName,
        String email,
        String headline,
        String summary,
        BigDecimal totalExperienceYears,
        EducationLevel highestEducation,
        String location,
        String linkedinUrl,
        String githubUrl,
        int completenessScore,
        List<SkillItem> skills,
        List<ProjectItem> projects,
        List<CertificationItem> certifications,
        Instant updatedAt
) {
    public record SkillItem(
            Long id,
            Long skillId,
            String skillName,
            String category,
            ProficiencyLevel proficiencyLevel,
            BigDecimal yearsOfExperience,
            SkillSource source
    ) {
        public static SkillItem from(CandidateSkill cs) {
            return new SkillItem(
                    cs.getId(),
                    cs.getSkill().getId(),
                    cs.getSkill().getCanonicalName(),
                    cs.getSkill().getCategory(),
                    cs.getProficiencyLevel(),
                    cs.getYearsOfExperience(),
                    cs.getSource()
            );
        }
    }

    public record ProjectItem(
            Long id,
            String title,
            String description,
            String techStack,
            String projectUrl,
            LocalDate startDate,
            LocalDate endDate
    ) {
        public static ProjectItem from(CandidateProject cp) {
            return new ProjectItem(
                    cp.getId(),
                    cp.getTitle(),
                    cp.getDescription(),
                    cp.getTechStack(),
                    cp.getProjectUrl(),
                    cp.getStartDate(),
                    cp.getEndDate()
            );
        }
    }

    public record CertificationItem(
            Long id,
            String name,
            String issuingOrg,
            LocalDate issueDate,
            LocalDate expiryDate,
            String credentialId
    ) {
        public static CertificationItem from(CandidateCertification cc) {
            return new CertificationItem(
                    cc.getId(),
                    cc.getName(),
                    cc.getIssuingOrg(),
                    cc.getIssueDate(),
                    cc.getExpiryDate(),
                    cc.getCredentialId()
            );
        }
    }

    public static CandidateProfileResponse from(CandidateProfile profile) {
        return new CandidateProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getUser().getFullName(),
                profile.getUser().getEmail(),
                profile.getHeadline(),
                profile.getSummary(),
                profile.getTotalExperienceYears(),
                profile.getHighestEducation(),
                profile.getLocation(),
                profile.getLinkedinUrl(),
                profile.getGithubUrl(),
                profile.getCompletenessScore(),
                profile.getSkills().stream().map(SkillItem::from).toList(),
                profile.getProjects().stream().map(ProjectItem::from).toList(),
                profile.getCertifications().stream().map(CertificationItem::from).toList(),
                profile.getUpdatedAt()
        );
    }
}
