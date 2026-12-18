package com.intellihire.user.service;

import com.intellihire.audit.service.AuditService;
import com.intellihire.authentication.repository.RefreshTokenRepository;
import com.intellihire.candidate.repository.CandidateProfileRepository;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.recruiter.repository.RecruiterProfileRepository;
import com.intellihire.user.entity.AccountStatus;
import com.intellihire.user.entity.User;
import com.intellihire.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AccountService {

    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditService auditService;

    public AccountService(
            UserRepository userRepository,
            CandidateProfileRepository candidateProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> exportMyData(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("exportedAt", Instant.now().toString());
        payload.put("userId", user.getId());
        payload.put("fullName", user.getFullName());
        payload.put("email", user.getEmail());
        payload.put("status", user.getStatus().name());
        payload.put("roles", user.getRoles().stream().map(r -> r.getName().name()).toList());

        candidateProfileRepository.findByUserId(userId).ifPresent(cp -> {
            Map<String, Object> cand = new LinkedHashMap<>();
            cand.put("headline", cp.getHeadline());
            cand.put("location", cp.getLocation());
            cand.put("totalExperienceYears", cp.getTotalExperienceYears());
            cand.put("highestEducation", cp.getHighestEducation());
            cand.put("skills", cp.getSkills().stream().map(s -> s.getSkill().getCanonicalName()).toList());
            payload.put("candidateProfile", cand);
        });

        recruiterProfileRepository.findByUserId(userId).ifPresent(rp -> {
            Map<String, Object> rec = new LinkedHashMap<>();
            rec.put("jobTitle", rp.getJobTitle());
            if (rp.getCompany() != null) {
                rec.put("companyName", rp.getCompany().getName());
            }
            payload.put("recruiterProfile", rec);
        });

        return payload;
    }

    @Transactional
    public void deleteMyAccount(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setStatus(AccountStatus.DELETED);
        user.setDeletedAt(Instant.now());
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(userId);
        auditService.record(userId, "DELETE_ACCOUNT", "USER", userId, Map.of("status", "DELETED"));
    }
}
