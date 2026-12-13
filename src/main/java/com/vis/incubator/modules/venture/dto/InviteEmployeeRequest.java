package com.vis.incubator.modules.venture.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InviteEmployeeRequest(
        @NotBlank(message = "Employee email address is required")
        @Email(message = "Invalid email format")
        String email,

        @NotBlank(message = "Job title is required")
        @Size(max = 100, message = "Job title must not exceed 100 characters")
        String jobTitle
) {}

