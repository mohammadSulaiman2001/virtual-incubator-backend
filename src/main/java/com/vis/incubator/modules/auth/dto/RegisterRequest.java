package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.user.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record RegisterRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, message = "Password must be at least 6 characters")
        String password,

        @NotBlank(message = "First name is required")
        String firstName,

        @NotBlank(message = "Last name is required")
        String lastName,

        String phoneNumber,

        @NotNull(message = "Role is required")
        Role role,

        Map<String, String> dynamicFields,

        Long employerVentureId,

        String jobTitle
) {
    public RegisterRequest(String email, String password, String firstName, String lastName, String phoneNumber, Role role, Map<String, String> dynamicFields) {
        this(email, password, firstName, lastName, phoneNumber, role, dynamicFields, null, null);
    }
}
