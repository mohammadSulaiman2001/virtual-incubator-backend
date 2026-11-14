package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;

public record RegisterResponse(
        Long userId,
        String email,
        Role role,
        AccountStatus status,
        String message,
        String verificationToken
) {}
