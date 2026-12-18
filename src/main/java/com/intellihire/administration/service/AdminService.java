package com.intellihire.administration.service;

import com.intellihire.administration.entity.PlatformSetting;
import com.intellihire.administration.repository.PlatformSettingRepository;
import com.intellihire.audit.service.AuditService;
import com.intellihire.authentication.dto.UserSummaryResponse;
import com.intellihire.common.PageResponse;
import com.intellihire.company.dto.CompanyResponse;
import com.intellihire.company.entity.Company;
import com.intellihire.company.entity.VerificationStatus;
import com.intellihire.company.repository.CompanyRepository;
import com.intellihire.exception.BusinessException;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.job.dto.JobResponse;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.matching.dto.MatchingWeights;
import com.intellihire.skill.entity.Skill;
import com.intellihire.skill.entity.SkillSynonym;
import com.intellihire.skill.repository.SkillRepository;
import com.intellihire.skill.repository.SkillSynonymRepository;
import com.intellihire.user.entity.AccountStatus;
import com.intellihire.user.entity.User;
import com.intellihire.user.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final SkillRepository skillRepository;
    private final SkillSynonymRepository synonymRepository;
    private final PlatformSettingRepository settingRepository;
    private final AuditService auditService;

    public AdminService(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            JobRepository jobRepository,
            SkillRepository skillRepository,
            SkillSynonymRepository synonymRepository,
            PlatformSettingRepository settingRepository,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.skillRepository = skillRepository;
        this.synonymRepository = synonymRepository;
        this.settingRepository = settingRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserSummaryResponse> listUsers(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable).map(UserSummaryResponse::from));
    }

    @Transactional
    public UserSummaryResponse updateUserStatus(Long adminId, Long targetUserId, AccountStatus status) {
        if (adminId.equals(targetUserId) && status != AccountStatus.ACTIVE) {
            throw new BusinessException("Administrators cannot suspend their own account");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", targetUserId));
        user.setStatus(status);
        User saved = userRepository.save(user);
        auditService.record(adminId, "UPDATE_USER_STATUS", "USER", targetUserId, Map.of("status", status.name()));
        return UserSummaryResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<CompanyResponse> listCompanies(Pageable pageable) {
        return PageResponse.from(companyRepository.findAll(pageable).map(CompanyResponse::from));
    }

    @Transactional
    public CompanyResponse verifyCompany(Long adminId, Long companyId, VerificationStatus status) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company", companyId));
        company.setVerificationStatus(status);
        company.setVerifiedBy(adminId);
        company.setVerifiedAt(Instant.now());
        Company saved = companyRepository.save(company);
        auditService.record(adminId, "VERIFY_COMPANY", "COMPANY", companyId, Map.of("status", status.name()));
        return CompanyResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> listJobs(Pageable pageable) {
        return PageResponse.from(jobRepository.findAll(pageable).map(JobResponse::from));
    }

    @Transactional
    public JobResponse moderateJob(Long adminId, Long jobId, JobStatus status, String moderationNote) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));
        job.setStatus(status);
        job.setModerationNote(moderationNote);
        if (status == JobStatus.PUBLISHED && job.getPublishedAt() == null) {
            job.setPublishedAt(Instant.now());
        }
        Job saved = jobRepository.save(job);
        auditService.record(adminId, "MODERATE_JOB", "JOB", jobId, Map.of("status", status.name()));
        return JobResponse.from(saved);
    }

    @Transactional
    public Skill createSkill(Long adminId, String canonicalName, String category, String description) {
        if (skillRepository.findByCanonicalNameIgnoreCase(canonicalName.trim()).isPresent()) {
            throw new BusinessException("Skill already exists: " + canonicalName, HttpStatus.CONFLICT);
        }
        Skill saved = skillRepository.save(new Skill(canonicalName.trim(), category.trim(), description));
        auditService.record(adminId, "CREATE_SKILL", "SKILL", saved.getId(), Map.of("canonicalName", saved.getCanonicalName()));
        return saved;
    }

    @Transactional
    public void addSkillSynonym(Long adminId, Long skillId, String synonym) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", skillId));
        if (synonymRepository.findBySynonymIgnoreCase(synonym.trim()).isPresent()) {
            throw new BusinessException("Synonym already exists: " + synonym, HttpStatus.CONFLICT);
        }
        synonymRepository.save(new SkillSynonym(skill, synonym.trim()));
        auditService.record(adminId, "ADD_SKILL_SYNONYM", "SKILL", skillId, Map.of("synonym", synonym.trim()));
    }

    @Transactional(readOnly = true)
    public List<PlatformSetting> listSettings() {
        return settingRepository.findAll();
    }

    @Transactional
    public MatchingWeights updateMatchingWeights(Long adminId, MatchingWeights weights) {
        saveSetting("matching.weight.semantic", String.valueOf(weights.semantic()), adminId);
        saveSetting("matching.weight.skill", String.valueOf(weights.skill()), adminId);
        saveSetting("matching.weight.experience", String.valueOf(weights.experience()), adminId);
        saveSetting("matching.weight.education", String.valueOf(weights.education()), adminId);
        saveSetting("matching.weight.project_cert", String.valueOf(weights.projectCert()), adminId);
        auditService.record(adminId, "UPDATE_MATCHING_WEIGHTS", "PLATFORM_SETTING", null,
                Map.of("semantic", weights.semantic(), "skill", weights.skill()));
        return weights;
    }

    private void saveSetting(String key, String value, Long adminId) {
        PlatformSetting setting = settingRepository.findById(key)
                .orElseGet(() -> new PlatformSetting(key, value, key));
        setting.setSettingValue(value);
        setting.setUpdatedBy(adminId);
        settingRepository.save(setting);
    }
}
