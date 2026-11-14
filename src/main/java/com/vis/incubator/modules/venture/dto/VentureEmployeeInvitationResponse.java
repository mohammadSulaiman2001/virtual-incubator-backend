package com.vis.incubator.modules.venture.dto;

import com.vis.incubator.modules.venture.model.InvitationStatus;
import com.vis.incubator.modules.venture.model.VentureEmployeeInvitation;

import java.time.Instant;

public record VentureEmployeeInvitationResponse(
        Long id,
        Long ventureId,
        String ventureName,
        String email,
        String jobTitle,
        InvitationStatus status,
        Instant expiresAt,
        Instant createdAt,
        Instant acceptedAt,
        String invitationToken
) {
    public static VentureEmployeeInvitationResponse fromEntity(VentureEmployeeInvitation entity) {
        String ventureName = entity.getVenture() != null
                ? entity.getVenture().getFirstName() + " " + entity.getVenture().getLastName()
                : "Venture";
        return new VentureEmployeeInvitationResponse(
                entity.getId(),
                entity.getVenture() != null ? entity.getVenture().getId() : null,
                ventureName,
                entity.getEmail(),
                entity.getJobTitle(),
                entity.getStatus(),
                entity.getExpiresAt(),
                entity.getCreatedAt(),
                entity.getAcceptedAt(),
                entity.getInvitationToken()
        );
    }
}

