package com.vis.incubator.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MailConfig {

    @Value("${app.email.verification-base-url:http://localhost:8080/api/v1/auth/verify-email}")
    private String verificationBaseUrl;

    @Value("${app.email.token-expiration-hours:24}")
    private int tokenExpirationHours;

    @Value("${app.email.from:no-reply@vis.com}")
    private String fromAddress;

    public String getVerificationBaseUrl() {
        return verificationBaseUrl;
    }

    public int getTokenExpirationHours() {
        return tokenExpirationHours;
    }

    public String getFromAddress() {
        return fromAddress;
    }
}
