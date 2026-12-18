package com.intellihire.recruiter.dto;

import com.intellihire.company.dto.CompanyResponse;
import com.intellihire.recruiter.entity.RecruiterProfile;

public record RecruiterProfileResponse(
        Long id,
        Long userId,
        String fullName,
        String email,
        String jobTitle,
        String phone,
        CompanyResponse company
) {
    public static RecruiterProfileResponse from(RecruiterProfile profile) {
        return new RecruiterProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getUser().getFullName(),
                profile.getUser().getEmail(),
                profile.getJobTitle(),
                profile.getPhone(),
                CompanyResponse.from(profile.getCompany())
        );
    }
}
