package com.intellihire.job.dto;

import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.company.dto.CompanyResponse;
import com.intellihire.job.entity.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record JobResponse(
        Long id,
        String title,
        String description,
        String responsibilities,
        String category,
        EmploymentType employmentType,
        String location,
        boolean remoteAllowed,
        BigDecimal minExperienceYears,
        BigDecimal maxExperienceYears,
        EducationLevel requiredEducation,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String currency,
        JobStatus status,
        Instant publishedAt,
        Instant closesAt,
        Instant createdAt,
        CompanyResponse company,
        List<JobSkillItem> skills
) {
    public record JobSkillItem(
            Long id,
            Long skillId,
            String skillName,
            String category,
            SkillRequirementType requirementType,
            BigDecimal minYears,
            BigDecimal weight
    ) {
        public static JobSkillItem from(JobSkill js) {
            return new JobSkillItem(
                    js.getId(),
                    js.getSkill().getId(),
                    js.getSkill().getCanonicalName(),
                    js.getSkill().getCategory(),
                    js.getRequirementType(),
                    js.getMinYears(),
                    js.getWeight()
            );
        }
    }

    public static JobResponse from(Job job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                job.getResponsibilities(),
                job.getCategory(),
                job.getEmploymentType(),
                job.getLocation(),
                job.isRemoteAllowed(),
                job.getMinExperienceYears(),
                job.getMaxExperienceYears(),
                job.getRequiredEducation(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getCurrency(),
                job.getStatus(),
                job.getPublishedAt(),
                job.getClosesAt(),
                job.getCreatedAt(),
                CompanyResponse.from(job.getCompany()),
                job.getSkills().stream().map(JobSkillItem::from).toList()
        );
    }
}
