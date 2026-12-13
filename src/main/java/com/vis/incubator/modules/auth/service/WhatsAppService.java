package com.vis.incubator.modules.auth.service;

public interface WhatsAppService {
    void sendOtp(String phoneNumber, String otpCode, String languageCode);
}

