package com.intellihire.job.service;

import com.intellihire.common.PageResponse;
import com.intellihire.exception.BusinessException;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.job.dto.CreateOrUpdateJobRequest;
import com.intellihire.job.dto.JobResponse;
import com.intellihire.job.dto.JobSkillRequest;
import com.intellihire.job.entity.EmploymentType;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobSkill;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.recruiter.service.RecruiterProfileService;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.service.SkillTaxonomyService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.*;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final RecruiterProfileService recruiterProfileService;
    private final SkillTaxonomyService skillTaxonomyService;

    public JobService(
            JobRepository jobRepository,
            RecruiterProfileService recruiterProfileService,
            SkillTaxonomyService skillTaxonomyService
    ) {
        this.jobRepository = jobRepository;
        this.recruiterProfileService = recruiterProfileService;
        this.skillTaxonomyService = skillTaxonomyService;
    }

    @Transactional
    public JobResponse createJob(Long userId, CreateOrUpdateJobRequest request) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(userId);
        if (recruiter.getCompany() == null) {
            throw new BusinessException("Please create your company profile before posting a job");
        }
        validateRanges(request);

        Job job = new Job(recruiter.getCompany(), recruiter, request.title().trim(), request.description().trim());
        applyJobFields(job, request);

        if (request.publishImmediately()) {
            job.setStatus(JobStatus.PUBLISHED);
            job.setPublishedAt(Instant.now());
        } else {
            job.setStatus(JobStatus.DRAFT);
        }

        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional
    public JobResponse updateJob(Long userId, Long jobId, CreateOrUpdateJobRequest request) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(userId);
        Job job = jobRepository.findByIdAndRecruiterId(jobId, recruiter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));
        validateRanges(request);
        applyJobFields(job, request);
        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional
    public JobResponse updateJobStatus(Long userId, Long jobId, JobStatus targetStatus) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(userId);
        Job job = jobRepository.findByIdAndRecruiterId(jobId, recruiter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));

        if (job.getStatus() == JobStatus.CLOSED && targetStatus != JobStatus.CLOSED) {
            throw new BusinessException("Closed jobs cannot be reopened; create a new posting instead");
        }
        if (targetStatus == JobStatus.PUBLISHED && job.getPublishedAt() == null) {
            job.setPublishedAt(Instant.now());
        }
        job.setStatus(targetStatus);
        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> listRecruiterJobs(Long userId, Pageable pageable) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(userId);
        Page<JobResponse> page = jobRepository.findByRecruiterIdOrderByCreatedAtDesc(recruiter.getId(), pageable)
                .map(JobResponse::from);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> searchPublishedJobs(
            String query,
            String category,
            String location,
            EmploymentType employmentType,
            Boolean remoteAllowed,
            Pageable pageable
    ) {
        Specification<Job> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), JobStatus.PUBLISHED));

            if (StringUtils.hasText(query)) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (StringUtils.hasText(category)) {
                predicates.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }
            if (StringUtils.hasText(location)) {
                predicates.add(cb.like(cb.lower(root.get("location")), "%" + location.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (employmentType != null) {
                predicates.add(cb.equal(root.get("employmentType"), employmentType));
            }
            if (remoteAllowed != null) {
                predicates.add(cb.equal(root.get("remoteAllowed"), remoteAllowed));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return PageResponse.from(jobRepository.findAll(spec, pageable).map(JobResponse::from));
    }

    @Transactional(readOnly = true)
    public JobResponse getPublishedJob(Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new BusinessException("Job is not currently published", HttpStatus.NOT_FOUND);
        }
        return JobResponse.from(job);
    }

    private void applyJobFields(Job job, CreateOrUpdateJobRequest request) {
        job.setTitle(request.title().trim());
        job.setDescription(request.description().trim());
        job.setResponsibilities(trimToNull(request.responsibilities()));
        job.setCategory(trimToNull(request.category()));
        job.setEmploymentType(request.employmentType() != null ? request.employmentType() : EmploymentType.FULL_TIME);
        job.setLocation(trimToNull(request.location()));
        job.setRemoteAllowed(request.remoteAllowed());
        job.setMinExperienceYears(request.minExperienceYears());
        job.setMaxExperienceYears(request.maxExperienceYears());
        job.setRequiredEducation(request.requiredEducation());
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        job.setCurrency(StringUtils.hasText(request.currency()) ? request.currency().trim().toUpperCase() : "INR");
        job.setClosesAt(request.closesAt());

        job.getSkills().clear();
        if (request.skills() != null) {
            Set<Long> seenSkillIds = new HashSet<>();
            for (JobSkillRequest sr : request.skills()) {
                Skill skill = skillTaxonomyService.resolveOrCreate(sr.skillName());
                if (seenSkillIds.add(skill.getId())) {
                    job.getSkills().add(new JobSkill(job, skill, sr.requirementType(), sr.minYears(), sr.weight()));
                }
            }
        }
    }

    private void validateRanges(CreateOrUpdateJobRequest request) {
        if (request.minExperienceYears() != null && request.maxExperienceYears() != null
                && request.maxExperienceYears().compareTo(request.minExperienceYears()) < 0) {
            throw new BusinessException("Max experience years cannot be less than min experience years");
        }
        if (request.salaryMin() != null && request.salaryMax() != null
                && request.salaryMax().compareTo(request.salaryMin()) < 0) {
            throw new BusinessException("Max salary cannot be less than min salary");
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
