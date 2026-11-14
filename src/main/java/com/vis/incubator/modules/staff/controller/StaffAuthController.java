package com.vis.incubator.modules.staff.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.modules.auth.dto.AuthResponse;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.staff.service.StaffAuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/v1/admin/auth", "/api/admin/auth"})
public class StaffAuthController {

    private final StaffAuthService staffAuthService;

    public StaffAuthController(StaffAuthService staffAuthService) {
        this.staffAuthService = staffAuthService;
    }

    /**
     * Internal Staff Login Endpoint.
     * Authenticates strictly against staff_users (ADMIN and MANAGER only).
     * Issues a JWT with claim realm: "STAFF" and authority ROLE_ADMIN or ROLE_MANAGER.
     * Rejects ecosystem users with 401 Unauthorized.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = staffAuthService.login(request);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }
}

