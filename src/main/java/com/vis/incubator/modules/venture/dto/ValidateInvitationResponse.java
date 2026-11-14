package com.vis.incubator.modules.venture.dto;

public record ValidateInvitationResponse(
        String email,
        String jobTitle,
        Long ventureId,
        String ventureName,
        boolean valid,
        String message
) {}

