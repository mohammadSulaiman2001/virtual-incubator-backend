package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.user.model.AccountStatus;

public record EmailVerificationResponse(
        boolean verified,
        AccountStatus newStatus,
        String message
) {}
