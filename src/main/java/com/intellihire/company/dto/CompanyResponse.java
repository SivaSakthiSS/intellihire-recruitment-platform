package com.intellihire.company.dto;

import com.intellihire.company.entity.Company;
import com.intellihire.company.entity.VerificationStatus;

import java.time.Instant;

public record CompanyResponse(
        Long id,
        String name,
        String industry,
        String website,
        String location,
        String description,
        VerificationStatus verificationStatus,
        Instant verifiedAt
) {
    public static CompanyResponse from(Company company) {
        if (company == null) {
            return null;
        }
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getIndustry(),
                company.getWebsite(),
                company.getLocation(),
                company.getDescription(),
                company.getVerificationStatus(),
                company.getVerifiedAt()
        );
    }
}
