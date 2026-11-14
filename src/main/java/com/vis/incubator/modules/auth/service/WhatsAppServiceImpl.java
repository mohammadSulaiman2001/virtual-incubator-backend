package com.vis.incubator.modules.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class WhatsAppServiceImpl implements WhatsAppService {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppServiceImpl.class);

    @Override
    public void sendOtp(String phoneNumber, String otpCode, String languageCode) {
        String lang = ("ar".equalsIgnoreCase(languageCode) || (languageCode != null && languageCode.startsWith("ar"))) ? "ar" : "en";
        String messageText;
        if ("ar".equals(lang)) {
            messageText = "رمز التحقق الخاص بك في نظام الحاضنة الافتراضية هو: " + otpCode + ". صالح لمدة 10 دقائق.";
        } else {
            messageText = "Your Virtual Incubator verification code is: " + otpCode + ". Valid for 10 minutes.";
        }

        log.info("=========================================================================================");
        log.info("[WHATSAPP OTP DISPATCH] Recipient: {}", phoneNumber);
        log.info("[WHATSAPP OTP CODE] {}", otpCode);
        log.info("[WHATSAPP OTP LANGUAGE] {}", lang);
        log.info("[WHATSAPP OTP CONTENT] {}", messageText);
        log.info("=========================================================================================");
        // Pluggable WhatsApp Business API / Twilio gateway can be integrated here
    }
}

