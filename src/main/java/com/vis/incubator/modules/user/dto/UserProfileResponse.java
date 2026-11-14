package com.vis.incubator.modules.user.dto;

import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;

import java.time.Instant;
import java.util.Map;

public record UserProfileResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phoneNumber,
        String profilePictureUrl,
        Role role,
        AccountStatus status,
        boolean emailVerified,
        Instant createdAt,
        Map<String, String> submittedFields,
        Long employerVentureId,
        String employerVentureName,
        String jobTitle
) {
    public UserProfileResponse(
            Long id,
            String email,
            String firstName,
            String lastName,
            String phoneNumber,
            String profilePictureUrl,
            Role role,
            AccountStatus status,
            boolean emailVerified,
            Instant createdAt,
            Map<String, String> submittedFields
    ) {
        this(id, email, firstName, lastName, phoneNumber, profilePictureUrl, role, status, emailVerified, createdAt, submittedFields, null, null, null);
    }

    public UserProfileResponse(
            Long id,
            String email,
            String firstName,
            String lastName,
            String phoneNumber,
            Role role,
            AccountStatus status,
            boolean emailVerified,
            Instant createdAt,
            Map<String, String> submittedFields
    ) {
        this(id, email, firstName, lastName, phoneNumber, null, role, status, emailVerified, createdAt, submittedFields, null, null, null);
    }
}

