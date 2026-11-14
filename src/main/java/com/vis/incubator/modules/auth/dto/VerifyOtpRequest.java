package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.auth.model.OtpChannel;
import com.vis.incubator.modules.auth.model.OtpPurpose;
import jakarta.validation.constraints.NotBlank;

public record VerifyOtpRequest(
        @NotBlank(message = "Identifier (email or phone number) is required")
        String identifier,

        @NotBlank(message = "OTP code is required")
        String otpCode,

        OtpChannel channel,
        OtpPurpose purpose
) {
    public OtpPurpose getEffectivePurpose() {
        return purpose != null ? purpose : OtpPurpose.REGISTRATION;
    }
}

