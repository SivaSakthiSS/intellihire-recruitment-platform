package com.intellihire.authentication.dto;

import com.intellihire.user.entity.AccountStatus;
import com.intellihire.user.entity.User;

import java.util.List;

public record UserSummaryResponse(
        Long id,
        String email,
        String fullName,
        AccountStatus status,
        List<String> roles
) {
    public static UserSummaryResponse from(User user) {
        List<String> roleNames = user.getRoles().stream()
                .map(r -> r.getName().name())
                .sorted()
                .toList();
        return new UserSummaryResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getStatus(),
                roleNames
        );
    }
}
