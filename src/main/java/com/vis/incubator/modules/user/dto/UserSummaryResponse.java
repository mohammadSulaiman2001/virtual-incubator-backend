package com.vis.incubator.modules.user.dto;

import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;

import java.time.Instant;

public record UserSummaryResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        Role role,
        AccountStatus status,
        boolean emailVerified,
        Instant createdAt
) {}
