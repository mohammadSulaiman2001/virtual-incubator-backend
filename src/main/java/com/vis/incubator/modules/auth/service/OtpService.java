package com.vis.incubator.modules.auth.service;

import com.vis.incubator.modules.auth.dto.SendOtpRequest;
import com.vis.incubator.modules.auth.dto.SendOtpResponse;
import com.vis.incubator.modules.auth.dto.VerifyOtpRequest;
import com.vis.incubator.modules.auth.dto.VerifyOtpResponse;

public interface OtpService {

    SendOtpResponse sendOtp(SendOtpRequest request, String acceptLanguage);

    VerifyOtpResponse verifyOtp(VerifyOtpRequest request, String acceptLanguage);

    String getLatestOtpForIdentifier(String identifier);
}

