package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.auth.model.OtpChannel;
import com.vis.incubator.modules.auth.model.OtpPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SendOtpRequest(
        @NotBlank(message = "Identifier (email or phone number) is required")
        String identifier,

        @NotNull(message = "Channel is required (EMAIL or WHATSAPP)")
        OtpChannel channel,

        OtpPurpose purpose
) {
    public OtpPurpose getEffectivePurpose() {
        return purpose != null ? purpose : OtpPurpose.REGISTRATION;
    }
}

