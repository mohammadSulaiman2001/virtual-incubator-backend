package com.vis.incubator.modules.venture.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.venture.dto.InviteEmployeeRequest;
import com.vis.incubator.modules.venture.dto.VentureEmployeeInvitationResponse;
import com.vis.incubator.modules.venture.dto.VentureTeamMemberResponse;
import com.vis.incubator.modules.venture.service.VentureEmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/venture/employees", "/api/venture/employees"})
@PreAuthorize("hasRole('VENTURE')")
public class VentureEmployeeController {

    private final VentureEmployeeService ventureEmployeeService;
    private final MessageService messageService;

    public VentureEmployeeController(VentureEmployeeService ventureEmployeeService, MessageService messageService) {
        this.ventureEmployeeService = ventureEmployeeService;
        this.messageService = messageService;
    }

    /**
     * POST /api/venture/employees/invite
     * Venture founder dispatches an invitation to a team member.
     */
    @PostMapping("/invite")
    public ResponseEntity<ApiResponse<VentureEmployeeInvitationResponse>> inviteEmployee(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestHeader(name = "Accept-Language", defaultValue = "en") String language,
            @Valid @RequestBody InviteEmployeeRequest request) {

        VentureEmployeeInvitationResponse response = ventureEmployeeService.inviteEmployee(
                userDetails.getUsername(),
                request,
                language
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                messageService.getMessageWithDefault("venture.invite.dispatched", "Invitation dispatched successfully"),
                response
        ));
    }

    /**
     * GET /api/venture/employees
     * Retrieves all active team members/employees belonging to the authenticated Venture.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<VentureTeamMemberResponse>>> getTeamMembers(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<VentureTeamMemberResponse> team = ventureEmployeeService.getTeamMembers(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(
                messageService.getMessageWithDefault("venture.team.retrieved", "Venture team members retrieved successfully"),
                team
        ));
    }

    /**
     * GET /api/venture/employees/invitations
     * Retrieves all invitations sent by this Venture.
     */
    @GetMapping("/invitations")
    public ResponseEntity<ApiResponse<List<VentureEmployeeInvitationResponse>>> getInvitations(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<VentureEmployeeInvitationResponse> invitations = ventureEmployeeService.getInvitations(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(
                messageService.getMessageWithDefault("venture.invitations.retrieved", "Invitations retrieved successfully"),
                invitations
        ));
    }

    /**
     * DELETE /api/venture/employees/invitations/{invitationId}
     * Revokes a pending invitation.
     */
    @DeleteMapping("/invitations/{invitationId}")
    public ResponseEntity<ApiResponse<Void>> revokeInvitation(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable("invitationId") Long invitationId) {

        ventureEmployeeService.revokeInvitation(userDetails.getUsername(), invitationId);
        return ResponseEntity.ok(ApiResponse.success(
                messageService.getMessageWithDefault("venture.invite.revoked_success", "Invitation revoked successfully")
        ));
    }

    /**
     * DELETE /api/venture/employees/{employeeId}
     * Removes an employee from the venture.
     */
    @DeleteMapping("/{employeeId}")
    public ResponseEntity<ApiResponse<Void>> removeEmployee(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable("employeeId") Long employeeId) {

        ventureEmployeeService.removeEmployee(userDetails.getUsername(), employeeId);
        return ResponseEntity.ok(ApiResponse.success(
                messageService.getMessageWithDefault("venture.employee.removed_success", "Employee removed from venture team successfully")
        ));
    }
}

