package com.intellihire.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CandidateCertificationRequest(
        @NotBlank(message = "Certification name is required")
        @Size(max = 180, message = "Certification name must not exceed 180 characters")
        String name,

        @NotBlank(message = "Issuing organization is required")
        @Size(max = 150, message = "Issuing organization must not exceed 150 characters")
        String issuingOrg,

        LocalDate issueDate,
        LocalDate expiryDate,

        @Size(max = 120, message = "Credential ID must not exceed 120 characters")
        String credentialId
) {
}
