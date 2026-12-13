package com.vis.incubator.modules.venture.service;

import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ConflictException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.common.security.JwtService;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.auth.dto.AuthResponse;
import com.vis.incubator.modules.auth.service.EmailService;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.AuthProvider;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import com.vis.incubator.modules.venture.dto.*;
import com.vis.incubator.modules.venture.model.InvitationStatus;
import com.vis.incubator.modules.venture.model.VentureEmployeeInvitation;
import com.vis.incubator.modules.venture.repository.VentureEmployeeInvitationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VentureEmployeeService {

    private static final Logger log = LoggerFactory.getLogger(VentureEmployeeService.class);

    private final UserRepository userRepository;
    private final VentureEmployeeInvitationRepository invitationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final MessageService messageService;

    public VentureEmployeeService(UserRepository userRepository,
                                  VentureEmployeeInvitationRepository invitationRepository,
                                  PasswordEncoder passwordEncoder,
                                  JwtService jwtService,
                                  EmailService emailService,
                                  MessageService messageService) {
        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.messageService = messageService;
    }

    /**
     * Authenticated VENTURE founder dispatches an invitation to an employee.
     */
    @Transactional
    public VentureEmployeeInvitationResponse inviteEmployee(String ventureEmail, InviteEmployeeRequest request, String language) {
        User venture = userRepository.findByEmail(ventureEmail.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Venture not found with email: " + ventureEmail));

        if (venture.getRole() != Role.VENTURE) {
            throw new AppException(messageService.getMessageWithDefault("venture.invite.forbidden", "Only VENTURE founders can invite employees"), HttpStatus.FORBIDDEN);
        }

        if (venture.getStatus() != AccountStatus.ACTIVE) {
            throw new AppException(messageService.getMessageWithDefault("venture.invite.not_active", "Venture account must be ACTIVE to invite employees"), HttpStatus.FORBIDDEN);
        }

        String targetEmail = request.email().trim().toLowerCase();

        // 1. Check if user already exists
        if (userRepository.existsByEmail(targetEmail)) {
            throw new ConflictException(messageService.getMessageWithDefault("venture.invite.already_user", "A user is already registered with email: " + targetEmail));
        }

        // 2. Check if a pending invite already exists for this venture & email
        if (invitationRepository.existsByVentureIdAndEmailAndStatus(venture.getId(), targetEmail, InvitationStatus.PENDING)) {
            throw new ConflictException(messageService.getMessageWithDefault("venture.invite.already_pending", "An invitation is already pending for: " + targetEmail));
        }

        String token = UUID.randomUUID().toString();
        Instant expiresAt = Instant.now().plus(7, ChronoUnit.DAYS);

        VentureEmployeeInvitation invitation = new VentureEmployeeInvitation(
                venture,
                targetEmail,
                request.jobTitle().trim(),
                token,
                expiresAt
        );

        VentureEmployeeInvitation saved = invitationRepository.save(invitation);

        String ventureName = venture.getFirstName() + " " + venture.getLastName();
        emailService.sendEmployeeInvitationEmail(targetEmail, ventureName, request.jobTitle().trim(), token, language);

        log.info("Venture '{}' ({}) invited employee '{}' with role EMPLOYEE and title '{}'",
                ventureName, venture.getId(), targetEmail, request.jobTitle());

        return VentureEmployeeInvitationResponse.fromEntity(saved);
    }

    /**
     * Public validation of invitation token when recipient accesses the invite link.
     */
    @Transactional(readOnly = true)
    public ValidateInvitationResponse validateInvitation(String token) {
        if (token == null || token.isBlank()) {
            throw new AppException(messageService.getMessageWithDefault("venture.invite.token_blank", "Invitation token cannot be blank"), HttpStatus.BAD_REQUEST);
        }

        VentureEmployeeInvitation invitation = invitationRepository.findByInvitationToken(token.trim())
                .orElseThrow(() -> new AppException(messageService.getMessageWithDefault("venture.invite.not_found", "Invalid invitation token"), HttpStatus.BAD_REQUEST));

        if (invitation.getStatus() == InvitationStatus.ACCEPTED) {
            throw new AppException(messageService.getMessageWithDefault("venture.invite.already_accepted", "This invitation has already been accepted"), HttpStatus.BAD_REQUEST);
        }

        if (invitation.getStatus() == InvitationStatus.REVOKED) {
            throw new AppException(messageService.getMessageWithDefault("venture.invite.revoked", "This invitation was revoked by the venture founder"), HttpStatus.BAD_REQUEST);
        }

        if (invitation.getExpiresAt().isBefore(Instant.now())) {
            invitation.setStatus(InvitationStatus.EXPIRED);
            invitationRepository.save(invitation);
            throw new AppException(messageService.getMessageWithDefault("venture.invite.expired", "This invitation has expired"), HttpStatus.BAD_REQUEST);
        }

        String ventureName = invitation.getVenture().getFirstName() + " " + invitation.getVenture().getLastName();
        return new ValidateInvitationResponse(
                invitation.getEmail(),
                invitation.getJobTitle(),
                invitation.getVenture().getId(),
                ventureName,
                true,
                messageService.getMessageWithDefault("venture.invite.valid", "Invitation is valid")
        );
    }

    /**
     * Accept invitation, register employee, mark invitation accepted, and return active JWT token.
     */
    @Transactional
    public AuthResponse acceptInvitation(AcceptInvitationRequest request) {
        VentureEmployeeInvitation invitation = invitationRepository.findByInvitationToken(request.token().trim())
                .orElseThrow(() -> new AppException(messageService.getMessageWithDefault("venture.invite.not_found", "Invalid invitation token"), HttpStatus.BAD_REQUEST));

        if (invitation.getStatus() != InvitationStatus.PENDING || invitation.getExpiresAt().isBefore(Instant.now())) {
            throw new AppException(messageService.getMessageWithDefault("venture.invite.invalid_or_expired", "This invitation is no longer valid or has expired"), HttpStatus.BAD_REQUEST);
        }

        String email = invitation.getEmail().toLowerCase().trim();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException(messageService.getMessageWithDefault("auth.email.conflict", "Email is already registered: " + email));
        }

        User employee = new User(
                email,
                passwordEncoder.encode(request.password()),
                request.firstName().trim(),
                request.lastName().trim(),
                request.phoneNumber() != null ? request.phoneNumber().trim() : null,
                Role.EMPLOYEE,
                AccountStatus.ACTIVE
        );

        employee.setEmailVerified(true);
        employee.setAuthProvider(AuthProvider.LOCAL);
        employee.setEmployerVenture(invitation.getVenture());
        employee.setJobTitle(invitation.getJobTitle());

        User savedEmployee = userRepository.save(employee);

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setAcceptedAt(Instant.now());
        invitationRepository.save(invitation);

        com.vis.incubator.common.security.CustomUserDetails userDetails =
                new com.vis.incubator.common.security.CustomUserDetails(savedEmployee);

        String token = jwtService.generateToken(
                userDetails,
                Map.of(
                        "role", savedEmployee.getRole().name(),
                        "userId", savedEmployee.getId(),
                        "employerVentureId", invitation.getVenture().getId()
                )
        );

        log.info("Employee registered and accepted invite: {} for venture: {}", savedEmployee.getEmail(), invitation.getVenture().getId());

        String welcomeMsg = messageService.getMessageWithDefault("venture.invite.accept_success", "Invitation accepted successfully! Welcome to the team.");
        return AuthResponse.of(
                token,
                savedEmployee.getId(),
                savedEmployee.getEmail(),
                savedEmployee.getRole().name(),
                savedEmployee.getStatus(),
                welcomeMsg
        );
    }

    /**
     * List all team members under the authenticated Venture.
     */
    @Transactional(readOnly = true)
    public List<VentureTeamMemberResponse> getTeamMembers(String ventureEmail) {
        User venture = userRepository.findByEmail(ventureEmail.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Venture not found with email: " + ventureEmail));

        return userRepository.findAll().stream()
                .filter(u -> u.getEmployerVenture() != null && u.getEmployerVenture().getId().equals(venture.getId()))
                .map(VentureTeamMemberResponse::fromEntity)
                .toList();
    }

    /**
     * List all sent invitations by this Venture.
     */
    @Transactional(readOnly = true)
    public List<VentureEmployeeInvitationResponse> getInvitations(String ventureEmail) {
        User venture = userRepository.findByEmail(ventureEmail.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Venture not found with email: " + ventureEmail));

        return invitationRepository.findByVentureIdOrderByCreatedAtDesc(venture.getId())
                .stream()
                .map(VentureEmployeeInvitationResponse::fromEntity)
                .toList();
    }

    /**
     * Revoke a pending invitation.
     */
    @Transactional
    public void revokeInvitation(String ventureEmail, Long invitationId) {
        User venture = userRepository.findByEmail(ventureEmail.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Venture not found with email: " + ventureEmail));

        VentureEmployeeInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found with id: " + invitationId));

        if (!invitation.getVenture().getId().equals(venture.getId())) {
            throw new AppException("Cannot revoke invitation belonging to another venture", HttpStatus.FORBIDDEN);
        }

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new AppException("Only PENDING invitations can be revoked", HttpStatus.BAD_REQUEST);
        }

        invitation.setStatus(InvitationStatus.REVOKED);
        invitationRepository.save(invitation);
        log.info("Venture {} revoked invitation {}", venture.getId(), invitationId);
    }

    /**
     * Remove an employee from the venture.
     */
    @Transactional
    public void removeEmployee(String ventureEmail, Long employeeId) {
        User venture = userRepository.findByEmail(ventureEmail.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Venture not found with email: " + ventureEmail));

        User employee = userRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + employeeId));

        if (employee.getEmployerVenture() == null || !employee.getEmployerVenture().getId().equals(venture.getId())) {
            throw new AppException("This employee does not belong to your venture", HttpStatus.FORBIDDEN);
        }

        employee.setEmployerVenture(null);
        employee.setStatus(AccountStatus.DEACTIVATED);
        userRepository.save(employee);
        log.info("Venture {} removed employee {}", venture.getId(), employeeId);
    }
}
