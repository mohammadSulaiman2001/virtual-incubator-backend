package com.vis.incubator.modules.auth.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.modules.auth.dto.SendOtpRequest;
import com.vis.incubator.modules.auth.dto.SendOtpResponse;
import com.vis.incubator.modules.auth.dto.VerifyOtpRequest;
import com.vis.incubator.modules.auth.dto.VerifyOtpResponse;
import com.vis.incubator.modules.auth.service.OtpService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping({"/api/v1/auth/otp", "/api/auth/otp"})
public class OtpController {

    private final OtpService otpService;

    public OtpController(OtpService otpService) {
        this.otpService = otpService;
    }

    /**
     * Send OTP verification code via EMAIL or WHATSAPP.
     */
    @PostMapping({"/send", "/request"})
    public ResponseEntity<ApiResponse<SendOtpResponse>> sendOtp(
            @Valid @RequestBody SendOtpRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {

        SendOtpResponse response = otpService.sendOtp(request, acceptLanguage);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * Verify OTP code and activate account (for REGISTRATION) or return JWT access token.
     */
    @PostMapping({"/verify", "/confirm"})
    public ResponseEntity<ApiResponse<VerifyOtpResponse>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {

        VerifyOtpResponse response = otpService.verifyOtp(request, acceptLanguage);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * Debug endpoint to retrieve the latest OTP code for testing.
     */
    @GetMapping("/debug")
    public ResponseEntity<ApiResponse<Map<String, String>>> getDebugOtp(@RequestParam("identifier") String identifier) {
        String code = otpService.getLatestOtpForIdentifier(identifier);
        return ResponseEntity.ok(ApiResponse.success("OTP retrieved for debug", Map.of("identifier", identifier, "otpCode", code)));
    }
}

