package com.vis.incubator.modules.auth.dto;

import com.vis.incubator.modules.auth.model.OtpChannel;
import com.vis.incubator.modules.auth.model.OtpPurpose;

public record SendOtpResponse(
        boolean sent,
        String identifier,
        OtpChannel channel,
        OtpPurpose purpose,
        String message
) {}

