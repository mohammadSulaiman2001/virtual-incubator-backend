package com.vis.incubator.modules.user.dto;

import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;

public record UserApprovalResponse(
        Long id,
        String email,
        Role role,
        AccountStatus status,
        String message
) {}
