package com.vis.incubator.modules.user.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.modules.user.dto.AccountStatusUpdateRequest;
import com.vis.incubator.modules.user.dto.UserApprovalResponse;
import com.vis.incubator.modules.user.dto.UserProfileResponse;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.service.UserManagementService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/management/users", "/api/manager"})
@PreAuthorize("hasRole('MANAGER')")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    /**
     * Advanced filtering for Manager Approvals using Spring Data JPA Specifications.
     * Endpoint: GET /api/manager/approvals
     * Query Parameters: role (VENTURE, MENTOR, PRACTITIONER), status (PENDING, ACTIVE, etc.), keyword, page, size, sort.
     */
    @GetMapping({"/approvals", "/users/approvals"})
    public ResponseEntity<ApiResponse<Page<UserProfileResponse>>> getApprovals(
            @RequestParam(name = "role", required = false) Role role,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "keyword", required = false) String keyword,
            @PageableDefault(page = 0, size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Page<UserProfileResponse> approvals = userManagementService.getApprovals(role, status, keyword, pageable);
        return ResponseEntity.ok(ApiResponse.success("Approvals retrieved successfully", approvals));
    }

    /**
     * Lists users, optionally filtered by status (e.g. PENDING_MANAGER_APPROVAL).
     */
    @GetMapping({"", "/users"})
    public ResponseEntity<ApiResponse<List<UserProfileResponse>>> getUsers(
            @RequestParam(name = "status", required = false) AccountStatus status) {
        List<UserProfileResponse> users = userManagementService.getUsersByStatus(status);
        return ResponseEntity.ok(ApiResponse.success("Users retrieved successfully", users));
    }

    /**
     * Retrieves full user profile including dynamic CMS submitted fields.
     */
    @GetMapping({"/{id}", "/users/{id}"})
    public ResponseEntity<ApiResponse<UserProfileResponse>> getUserById(@PathVariable("id") Long id) {
        UserProfileResponse user = userManagementService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success("User retrieved successfully", user));
    }

    /**
     * Approves user in PENDING_MANAGER_APPROVAL, transitioning them to ACTIVE.
     */
    @PatchMapping({"/{id}/approve", "/users/{id}/approve"})
    public ResponseEntity<ApiResponse<UserApprovalResponse>> approveUser(@PathVariable("id") Long id) {
        UserApprovalResponse response = userManagementService.approveUser(id);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * Rejects user registration.
     */
    @PatchMapping({"/{id}/reject", "/users/{id}/reject"})
    public ResponseEntity<ApiResponse<UserApprovalResponse>> rejectUser(
            @PathVariable("id") Long id,
            @RequestBody(required = false) AccountStatusUpdateRequest request) {
        String reason = (request != null) ? request.reason() : null;
        UserApprovalResponse response = userManagementService.rejectUser(id, reason);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * Suspends or deactivates an active user account.
     */
    @PatchMapping({"/{id}/deactivate", "/users/{id}/deactivate"})
    public ResponseEntity<ApiResponse<UserApprovalResponse>> deactivateUser(
            @PathVariable("id") Long id,
            @RequestBody(required = false) AccountStatusUpdateRequest request) {
        String reason = (request != null) ? request.reason() : null;
        UserApprovalResponse response = userManagementService.deactivateUser(id, reason);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }

    /**
     * Reactivates a deactivated user account.
     */
    @PatchMapping({"/{id}/reactivate", "/users/{id}/reactivate"})
    public ResponseEntity<ApiResponse<UserApprovalResponse>> reactivateUser(@PathVariable("id") Long id) {
        UserApprovalResponse response = userManagementService.reactivateUser(id);
        return ResponseEntity.ok(ApiResponse.success(response.message(), response));
    }
}
