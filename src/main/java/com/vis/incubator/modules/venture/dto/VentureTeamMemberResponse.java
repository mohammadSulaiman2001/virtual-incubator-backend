package com.vis.incubator.modules.venture.dto;

import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;

import java.time.Instant;

public record VentureTeamMemberResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phoneNumber,
        String profilePictureUrl,
        Role role,
        String jobTitle,
        AccountStatus status,
        Instant joinedAt
) {
    public static VentureTeamMemberResponse fromEntity(User user) {
        return new VentureTeamMemberResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhoneNumber(),
                user.getProfilePictureUrl(),
                user.getRole(),
                user.getJobTitle(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}

