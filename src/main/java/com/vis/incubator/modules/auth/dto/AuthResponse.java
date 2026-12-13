package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.user.model.AccountStatus;

public record AuthResponse(
        String token,
        String tokenType,
        Long userId,
        String email,
        String role,
        AccountStatus status,
        String message
) {
    public static AuthResponse of(String token, Long userId, String email, String role, AccountStatus status, String message) {
        return new AuthResponse(token, "Bearer", userId, email, role, status, message);
    }
}
