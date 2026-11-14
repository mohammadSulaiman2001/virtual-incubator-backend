package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.user.model.AccountStatus;

public record VerifyOtpResponse(
        boolean verified,
        String message,
        String token,
        Long userId,
        String email,
        String role,
        AccountStatus status
) {}

