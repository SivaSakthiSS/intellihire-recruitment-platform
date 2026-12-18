package com.intellihire.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpsertCompanyRequest(
        @NotBlank(message = "Company name is required")
        @Size(min = 2, max = 180, message = "Company name must be between 2 and 180 characters")
        String name,

        @Size(max = 100, message = "Industry must not exceed 100 characters")
        String industry,

        @Size(max = 255, message = "Website must not exceed 255 characters")
        String website,

        @Size(max = 150, message = "Location must not exceed 150 characters")
        String location,

        @Size(max = 3000, message = "Description must not exceed 3000 characters")
        String description
) {
}
