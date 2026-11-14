package com.vis.incubator.modules.auth.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.modules.auth.dto.AuthResponse;
import com.vis.incubator.modules.venture.dto.AcceptInvitationRequest;
import com.vis.incubator.modules.venture.dto.ValidateInvitationResponse;
import com.vis.incubator.modules.venture.service.VentureEmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/auth/invitation", "/api/auth/invitation"})
public class InvitationAuthController {

    private final VentureEmployeeService ventureEmployeeService;

    public InvitationAuthController(VentureEmployeeService ventureEmployeeService) {
        this.ventureEmployeeService = ventureEmployeeService;
    }

    /**
     * GET /api/auth/invitation/validate?token=...
     * Pre-validates the invitation token when the prospective employee clicks the email link.
     */
    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<ValidateInvitationResponse>> validateInvitation(
            @RequestParam("token") String token) {

        ValidateInvitationResponse response = ventureEmployeeService.validateInvitation(token);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * POST /api/auth/invitation/accept
     * Completes employee onboarding, sets password, marks account ACTIVE, and returns JWT token.
     */
    @PostMapping("/accept")
    public ResponseEntity<ApiResponse<AuthResponse>> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request) {

        AuthResponse response = ventureEmployeeService.acceptInvitation(request);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }
}

