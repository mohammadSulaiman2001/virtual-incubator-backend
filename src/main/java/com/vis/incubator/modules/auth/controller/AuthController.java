package com.vis.incubator.modules.auth.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.auth.dto.*;
import com.vis.incubator.modules.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping({"/api/v1/auth", "/api/auth"})
public class AuthController {

    private final AuthService authService;
    private final MessageService messageService;

    public AuthController(AuthService authService, MessageService messageService) {
        this.authService = authService;
        this.messageService = messageService;
    }

    /**
     * User registration supporting both /signup and /register paths,
     * reading Accept-Language header for multi-language email templates.
     */
    @PostMapping({"/register", "/signup"})
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {

        RegisterResponse response = authService.register(request, acceptLanguage);

        HttpHeaders headers = new HttpHeaders();
        if (response.verificationToken() != null) {
            headers.add("X-Debug-Verification-Token", response.verificationToken());
        }

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .headers(headers)
                .body(ApiResponse.success(response.message(), response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * Google OAuth2 Login endpoint for seamless authentication / signup.
     */
    @PostMapping("/google")
    public ResponseEntity<ApiResponse<AuthResponse>> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        AuthResponse response = authService.googleLogin(request);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * Email verification endpoint supporting both GET and POST for /verify-email and /verify.
     */
    @RequestMapping(value = {"/verify-email", "/verify"}, method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<ApiResponse<EmailVerificationResponse>> verifyEmail(
            @RequestParam(value = "token", required = false) String tokenParam,
            @RequestBody(required = false) Map<String, String> body) {
        String token = tokenParam;
        if ((token == null || token.isBlank()) && body != null) {
            token = body.get("token");
        }
        EmailVerificationResponse response = authService.verifyEmail(token);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * Secure logout endpoint: blacklists current JWT token and clears security context.
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        authService.logout(authHeader);
        return ResponseEntity.ok(ApiResponse.success(messageService.getMessage("auth.logout.success"), null));
    }

    /**
     * Forgot password flow: triggers email with password reset token using CMS templates.
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {

        String message = authService.forgotPassword(request, acceptLanguage);
        return ResponseEntity.ok(ApiResponse.success(message, null));
    }

    /**
     * Reset password flow: validates token and updates user password securely.
     */
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        String message = authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success(message, null));
    }

    @GetMapping("/debug/token")
    public ResponseEntity<ApiResponse<Map<String, String>>> getDebugToken(@RequestParam("email") String email) {
        String token = authService.getLatestVerificationTokenForEmail(email);
        return ResponseEntity.ok(ApiResponse.success("Verification token retrieved", Map.of("token", token, "email", email)));
    }

    @GetMapping("/debug/reset-token")
    public ResponseEntity<ApiResponse<Map<String, String>>> getDebugResetToken(@RequestParam("email") String email) {
        String token = authService.getLatestResetTokenForEmail(email);
        return ResponseEntity.ok(ApiResponse.success("Reset token retrieved", Map.of("token", token, "email", email)));
    }
}
