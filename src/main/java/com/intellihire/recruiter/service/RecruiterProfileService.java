package com.intellihire.recruiter.service;

import com.intellihire.company.dto.CompanyResponse;
import com.intellihire.company.dto.UpsertCompanyRequest;
import com.intellihire.company.entity.Company;
import com.intellihire.company.entity.VerificationStatus;
import com.intellihire.company.repository.CompanyRepository;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.recruiter.dto.RecruiterProfileResponse;
import com.intellihire.recruiter.dto.UpdateRecruiterProfileRequest;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.recruiter.repository.RecruiterProfileRepository;
import com.intellihire.user.entity.User;
import com.intellihire.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class RecruiterProfileService {

    private final RecruiterProfileRepository recruiterProfileRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

    public RecruiterProfileService(
            RecruiterProfileRepository recruiterProfileRepository,
            CompanyRepository companyRepository,
            UserRepository userRepository
    ) {
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public RecruiterProfileResponse getMyProfile(Long userId) {
        return RecruiterProfileResponse.from(getOrCreateProfileEntity(userId));
    }

    @Transactional
    public RecruiterProfileResponse updateMyProfile(Long userId, UpdateRecruiterProfileRequest request) {
        RecruiterProfile profile = getOrCreateProfileEntity(userId);
        profile.setJobTitle(trimToNull(request.jobTitle()));
        profile.setPhone(trimToNull(request.phone()));
        return RecruiterProfileResponse.from(recruiterProfileRepository.save(profile));
    }

    @Transactional
    public CompanyResponse getMyCompany(Long userId) {
        RecruiterProfile profile = getOrCreateProfileEntity(userId);
        if (profile.getCompany() == null) {
            throw new ResourceNotFoundException("Company profile has not been created yet");
        }
        return CompanyResponse.from(profile.getCompany());
    }

    @Transactional
    public CompanyResponse upsertMyCompany(Long userId, UpsertCompanyRequest request) {
        RecruiterProfile profile = getOrCreateProfileEntity(userId);
        Company company = profile.getCompany();

        if (company == null) {
            company = new Company(
                    request.name().trim(),
                    trimToNull(request.industry()),
                    trimToNull(request.website()),
                    trimToNull(request.location()),
                    trimToNull(request.description())
            );
            company.setVerificationStatus(VerificationStatus.PENDING);
            company = companyRepository.save(company);
            profile.setCompany(company);
            recruiterProfileRepository.save(profile);
        } else {
            company.setName(request.name().trim());
            company.setIndustry(trimToNull(request.industry()));
            company.setWebsite(trimToNull(request.website()));
            company.setLocation(trimToNull(request.location()));
            company.setDescription(trimToNull(request.description()));
            company = companyRepository.save(company);
        }
        return CompanyResponse.from(company);
    }

    @Transactional
    public RecruiterProfile getOrCreateProfileEntity(Long userId) {
        return recruiterProfileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
                    return recruiterProfileRepository.save(new RecruiterProfile(user));
                });
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
