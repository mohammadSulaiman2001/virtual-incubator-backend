package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.user.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record GoogleLoginRequest(
        @NotBlank(message = "Email address is required")
        @Email(message = "Invalid email format")
        String email,

        String firstName,
        String lastName,
        String googleId,
        String idToken,
        Role role,
        Map<String, String> dynamicFields
) {
    public GoogleLoginRequest(String email, String firstName, String lastName, String googleId, String idToken, Role role) {
        this(email, firstName, lastName, googleId, idToken, role, null);
    }
}

