package com.intellihire.matching.dto;

import com.intellihire.candidate.entity.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Privacy-preserving candidate representation for matching.
 * Explicitly excludes protected or identifying attributes (name, email, phone, gender, age, photo, address).
 */
public record AnonymizedCandidateInput(
        Long candidateId,
        String headline,
        String summary,
        String resumeText,
        BigDecimal totalExperienceYears,
        EducationLevel highestEducation,
        List<SkillEntry> skills,
        List<ProjectEntry> projects,
        List<CertificationEntry> certifications
) {
    public record SkillEntry(
            Long skillId,
            String canonicalName,
            ProficiencyLevel proficiencyLevel,
            BigDecimal yearsOfExperience
    ) {
    }

    public record ProjectEntry(
            String title,
            String description,
            String techStack
    ) {
    }

    public record CertificationEntry(
            String name,
            String issuingOrg
    ) {
    }

    public static AnonymizedCandidateInput from(CandidateProfile profile, String activeResumeRawText) {
        return new AnonymizedCandidateInput(
                profile.getId(),
                profile.getHeadline(),
                profile.getSummary(),
                activeResumeRawText,
                profile.getTotalExperienceYears(),
                profile.getHighestEducation(),
                profile.getSkills().stream()
                        .map(cs -> new SkillEntry(
                                cs.getSkill().getId(),
                                cs.getSkill().getCanonicalName(),
                                cs.getProficiencyLevel(),
                                cs.getYearsOfExperience()
                        ))
                        .toList(),
                profile.getProjects().stream()
                        .map(cp -> new ProjectEntry(cp.getTitle(), cp.getDescription(), cp.getTechStack()))
                        .toList(),
                profile.getCertifications().stream()
                        .map(cc -> new CertificationEntry(cc.getName(), cc.getIssuingOrg()))
                        .toList()
        );
    }

    public String toCombinedProfessionalText() {
        StringBuilder sb = new StringBuilder();
        if (headline != null) sb.append(headline).append(' ');
        if (summary != null) sb.append(summary).append(' ');
        if (resumeText != null) sb.append(resumeText).append(' ');
        for (SkillEntry s : skills) {
            sb.append(s.canonicalName()).append(' ');
        }
        for (ProjectEntry p : projects) {
            if (p.title() != null) sb.append(p.title()).append(' ');
            if (p.techStack() != null) sb.append(p.techStack()).append(' ');
            if (p.description() != null) sb.append(p.description()).append(' ');
        }
        for (CertificationEntry c : certifications) {
            if (c.name() != null) sb.append(c.name()).append(' ');
        }
        return sb.toString().trim();
    }
}
