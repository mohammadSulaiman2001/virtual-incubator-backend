package com.vis.incubator.modules.auth.service;

import com.vis.incubator.common.config.MailConfig;
import com.vis.incubator.common.exception.AccountStatusException;
import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ConflictException;
import com.vis.incubator.common.exception.InvalidTokenException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.common.security.CustomUserDetails;
import com.vis.incubator.common.security.JwtService;
import com.vis.incubator.common.security.TokenBlacklistService;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.auth.dto.*;
import com.vis.incubator.modules.auth.model.EmailVerificationToken;
import com.vis.incubator.modules.auth.model.PasswordResetToken;
import com.vis.incubator.modules.auth.repository.EmailVerificationTokenRepository;
import com.vis.incubator.modules.auth.repository.PasswordResetTokenRepository;
import com.vis.incubator.modules.cms.service.CmsFormService;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.AuthProvider;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final StaffUserRepository staffUserRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final CmsFormService cmsFormService;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MailConfig mailConfig;
    private final TokenBlacklistService tokenBlacklistService;
    private final MessageService messageService;

    public AuthService(UserRepository userRepository,
                       StaffUserRepository staffUserRepository,
                       EmailVerificationTokenRepository tokenRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       CmsFormService cmsFormService,
                       EmailService emailService,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       MailConfig mailConfig,
                       TokenBlacklistService tokenBlacklistService,
                       MessageService messageService) {
        this.userRepository = userRepository;
        this.staffUserRepository = staffUserRepository;
        this.tokenRepository = tokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.cmsFormService = cmsFormService;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mailConfig = mailConfig;
        this.tokenBlacklistService = tokenBlacklistService;
        this.messageService = messageService;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        return register(request, "en");
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request, String acceptLanguage) {
        String cleanEmail = request.email().trim().toLowerCase();

        if (staffUserRepository.existsByEmail(cleanEmail) || userRepository.existsByEmail(cleanEmail)) {
            throw new ConflictException(messageService.getMessage("auth.email.conflict", cleanEmail));
        }

        if (request.role() == Role.ADMIN || request.role() == Role.MANAGER) {
            throw new AppException("Internal staff roles cannot register via public registration endpoint", HttpStatus.FORBIDDEN);
        }

        if (request.role() == Role.EMPLOYEE) {
            if (request.employerVentureId() == null) {
                throw new AppException(messageService.getMessage("auth.registration.public_not_allowed", request.role()), HttpStatus.FORBIDDEN);
            }
        } else if (!request.role().isPublicSignupAllowed()) {
            throw new AppException(messageService.getMessage("auth.registration.public_not_allowed", request.role()), HttpStatus.FORBIDDEN);
        }

        User employerVenture = null;
        if (request.role() == Role.EMPLOYEE || request.employerVentureId() != null) {
            if (request.employerVentureId() != null) {
                employerVenture = userRepository.findById(request.employerVentureId())
                        .orElseThrow(() -> new ResourceNotFoundException("Employer venture not found with id: " + request.employerVentureId()));
                if (employerVenture.getRole() != Role.VENTURE) {
                    throw new AppException("Target employer must have VENTURE role", HttpStatus.BAD_REQUEST);
                }
            }
        }

        // Create user in PENDING_EMAIL_VERIFICATION status
        User user = new User(
                cleanEmail,
                passwordEncoder.encode(request.password()),
                request.firstName().trim(),
                request.lastName().trim(),
                request.phoneNumber() != null ? request.phoneNumber().trim() : null,
                request.role(),
                AccountStatus.PENDING_EMAIL_VERIFICATION
        );
        user.setEmailVerified(false);
        user.setWhatsappVerified(false);
        if (employerVenture != null) {
            user.setEmployerVenture(employerVenture);
            user.setJobTitle(request.jobTitle());
        }

        User savedUser = userRepository.save(user);

        // Validate and store dynamic CMS fields for this role
        cmsFormService.validateAndSaveSubmittedFields(savedUser, request.dynamicFields());

        // Generate email verification token (24-hour expiration)
        String tokenString = UUID.randomUUID().toString();
        Instant expiryDate = Instant.now().plus(mailConfig.getTokenExpirationHours(), ChronoUnit.HOURS);
        EmailVerificationToken verificationToken = new EmailVerificationToken(tokenString, savedUser, expiryDate);
        tokenRepository.save(verificationToken);

        // Send multi-language email using template from database
        emailService.sendVerificationEmail(savedUser.getEmail(), savedUser.getFirstName(), tokenString, acceptLanguage);

        log.info("Registered new user id: {}, email: {}, role: {}, language: {}",
                savedUser.getId(), savedUser.getEmail(), savedUser.getRole(), acceptLanguage);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getRole(),
                savedUser.getStatus(),
                messageService.getMessage("auth.registration.success"),
                tokenString
        );
    }

    @Transactional
    public EmailVerificationResponse verifyEmail(String tokenString) {
        if (tokenString == null || tokenString.isBlank()) {
            throw new InvalidTokenException(messageService.getMessage("auth.token.blank"));
        }

        EmailVerificationToken verificationToken = tokenRepository.findByToken(tokenString.trim())
                .orElseThrow(() -> new InvalidTokenException(messageService.getMessage("auth.token.invalid")));

        if (verificationToken.isUsed()) {
            throw new InvalidTokenException(messageService.getMessage("auth.token.used"));
        }

        if (verificationToken.isExpired()) {
            throw new InvalidTokenException(messageService.getMessage("auth.token.expired"));
        }

        verificationToken.setUsed(true);
        tokenRepository.save(verificationToken);

        User user = verificationToken.getUser();
        user.setEmailVerified(true);

        AccountStatus newStatus;
        String message;

        // Onboarding State Machine Logic
        if (user.getRole() == Role.LEARNER || user.getRole() == Role.PRACTITIONER || user.getRole() == Role.EMPLOYEE) {
            newStatus = AccountStatus.ACTIVE;
            message = messageService.getMessage("auth.email.verified_active");
        } else {
            // MENTOR, INVESTOR, VENTURE
            newStatus = AccountStatus.PENDING_MANAGER_APPROVAL;
            message = messageService.getMessage("auth.email.verified_pending_manager");
        }

        user.setStatus(newStatus);
        userRepository.save(user);

        log.info("Email verified for user id: {}, role: {}, transitioned to status: {}", user.getId(), user.getRole(), newStatus);

        return new EmailVerificationResponse(true, newStatus, message);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();

        // Reject if staff member tries to log in via ecosystem public endpoint
        if (staffUserRepository.existsByEmail(cleanEmail)) {
            throw new AppException(
                    messageService.getMessageWithDefault("auth.staff.cannot_login_public", "Internal staff (ADMIN/MANAGER) must log in via the staff portal at /api/admin/auth/login"),
                    HttpStatus.FORBIDDEN
            );
        }

        User user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new BadCredentialsException(messageService.getMessage("auth.login.bad_credentials")));

        if (user.getRole() == Role.ADMIN || user.getRole() == Role.MANAGER) {
            throw new AppException(
                    messageService.getMessageWithDefault("auth.staff.cannot_login_public", "Internal staff (ADMIN/MANAGER) must log in via the staff portal at /api/admin/auth/login"),
                    HttpStatus.FORBIDDEN
            );
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException(messageService.getMessage("auth.login.bad_credentials"));
        }

        // 'Either/Or' Verification Check: user must verify via either Email or WhatsApp
        if (!user.isAccountVerified()) {
            throw new AccountStatusException(messageService.getMessage("auth.account.unverified_either_or"), user.getStatus());
        }

        // Strict Login Rule: Users can ONLY authenticate if status is ACTIVE
        if (user.getStatus() != AccountStatus.ACTIVE) {
            switch (user.getStatus()) {
                case PENDING_EMAIL_VERIFICATION, PENDING_VERIFICATION ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.unverified_either_or"), user.getStatus());
                case PENDING_MANAGER_APPROVAL ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.pending_manager"), user.getStatus());
                case DEACTIVATED ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.deactivated"), user.getStatus());
                case REJECTED ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.rejected"), user.getStatus());
                default ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.not_active", user.getStatus()), user.getStatus());
            }
        }

        // Generate JWT token with custom claims
        return createAuthResponse(user, messageService.getMessage("auth.login.success"));
    }

    /**
     * Seamless Google / Gmail OAuth2 Login or Signup.
     */
    @Transactional(noRollbackFor = AccountStatusException.class)
    public AuthResponse googleLogin(GoogleLoginRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(cleanEmail).orElseGet(() -> {
            Role assignedRole = (request.role() != null && request.role().isPublicSignupAllowed())
                    ? request.role()
                    : Role.LEARNER;

            AccountStatus initialStatus = (assignedRole == Role.LEARNER || assignedRole == Role.PRACTITIONER)
                    ? AccountStatus.ACTIVE
                    : AccountStatus.PENDING_MANAGER_APPROVAL;

            String fName = (request.firstName() != null && !request.firstName().isBlank()) ? request.firstName().trim() : "Google";
            String lName = (request.lastName() != null && !request.lastName().isBlank()) ? request.lastName().trim() : "User";

            User newUser = new User(
                    cleanEmail,
                    passwordEncoder.encode(UUID.randomUUID().toString()),
                    fName,
                    lName,
                    null,
                    assignedRole,
                    initialStatus
            );
            newUser.setEmailVerified(true);
            newUser.setAuthProvider(AuthProvider.GOOGLE);
            newUser.setProviderId(request.googleId());
            User saved = userRepository.save(newUser);

            if (request.dynamicFields() != null && !request.dynamicFields().isEmpty()) {
                cmsFormService.validateAndSaveSubmittedFields(saved, request.dynamicFields());
            }

            return saved;
        });

        // If existing user passed dynamicFields, upsert them
        if (request.dynamicFields() != null && !request.dynamicFields().isEmpty()) {
            cmsFormService.upsertSubmittedFields(user, request.dynamicFields(), false);
        }

        // If existing user verified via Google OAuth2, ensure emailVerified is true
        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
            if (user.getStatus() == AccountStatus.PENDING_EMAIL_VERIFICATION) {
                if (user.getRole() == Role.LEARNER || user.getRole() == Role.PRACTITIONER) {
                    user.setStatus(AccountStatus.ACTIVE);
                } else {
                    user.setStatus(AccountStatus.PENDING_MANAGER_APPROVAL);
                }
            }
            userRepository.save(user);
        }

        if (user.getStatus() != AccountStatus.ACTIVE) {
            switch (user.getStatus()) {
                case PENDING_MANAGER_APPROVAL ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.pending_manager"), user.getStatus());
                case DEACTIVATED ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.deactivated"), user.getStatus());
                case REJECTED ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.rejected"), user.getStatus());
                default ->
                        throw new AccountStatusException(messageService.getMessage("auth.account.not_active", user.getStatus()), user.getStatus());
            }
        }

        log.info("User authenticated via Google OAuth2: {} [role={}, status={}]", user.getEmail(), user.getRole(), user.getStatus());
        return createAuthResponse(user, messageService.getMessage("auth.google.success"));
    }

    /**
     * Invalidate session and blacklist current JWT token.
     */
    public void logout(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String jwt = authHeader.substring(7).trim();
            try {
                Date expiration = jwtService.extractExpiration(jwt);
                Instant expiry = (expiration != null) ? expiration.toInstant() : Instant.now().plusSeconds(86400);
                tokenBlacklistService.blacklistToken(jwt, expiry);
                log.info("JWT token successfully blacklisted on logout");
            } catch (Exception e) {
                log.warn("Could not parse token expiration for blacklisting, using default 24h: {}", e.getMessage());
                tokenBlacklistService.blacklistToken(jwt, Instant.now().plusSeconds(86400));
            }
        }
        SecurityContextHolder.clearContext();
    }

    /**
     * Triggers a password reset token and emails it to the user.
     */
    @Transactional
    public String forgotPassword(ForgotPasswordRequest request, String acceptLanguage) {
        String cleanEmail = request.email().trim().toLowerCase();

        userRepository.findByEmail(cleanEmail).ifPresent(user -> {
            String resetToken = UUID.randomUUID().toString();
            Instant expiry = Instant.now().plus(24, ChronoUnit.HOURS);

            PasswordResetToken token = new PasswordResetToken(resetToken, user, expiry);
            passwordResetTokenRepository.save(token);

            emailService.sendPasswordResetEmail(user.getEmail(), user.getFirstName(), resetToken, acceptLanguage);
            log.info("Generated password reset token for user {}: {}", user.getEmail(), resetToken);
        });

        return messageService.getMessage("auth.password.reset_requested");
    }

    /**
     * Validates reset token and securely updates password.
     */
    @Transactional
    public String resetPassword(ResetPasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new AppException(messageService.getMessage("auth.password.mismatch"), HttpStatus.BAD_REQUEST);
        }

        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(request.token().trim())
                .orElseThrow(() -> new InvalidTokenException(messageService.getMessage("auth.password.token_invalid")));

        if (resetToken.isUsed()) {
            throw new InvalidTokenException(messageService.getMessage("auth.password.token_used"));
        }

        if (resetToken.isExpired()) {
            throw new InvalidTokenException(messageService.getMessage("auth.password.token_expired"));
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        log.info("Password successfully reset for user id: {}, email: {}", user.getId(), user.getEmail());
        return messageService.getMessage("auth.password.reset_success");
    }

    private AuthResponse createAuthResponse(User user, String successMessage) {
        CustomUserDetails userDetails = new CustomUserDetails(user);
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", user.getId());
        extraClaims.put("role", user.getRole().name());
        extraClaims.put("email", user.getEmail());
        extraClaims.put("realm", "ECOSYSTEM");
        if (user.getEmployerVenture() != null) {
            extraClaims.put("employerVentureId", user.getEmployerVenture().getId());
        }
        if (user.getJobTitle() != null) {
            extraClaims.put("jobTitle", user.getJobTitle());
        }

        String jwtToken = jwtService.generateToken(userDetails, extraClaims);
        return AuthResponse.of(
                jwtToken,
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus(),
                successMessage
        );
    }

    @Transactional(readOnly = true)
    public String getLatestVerificationTokenForEmail(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return tokenRepository.findByUser(user)
                .map(EmailVerificationToken::getToken)
                .orElseThrow(() -> new ResourceNotFoundException("No verification token found for user: " + email));
    }

    @Transactional(readOnly = true)
    public String getLatestResetTokenForEmail(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return passwordResetTokenRepository.findFirstByUserOrderByCreatedAtDesc(user)
                .map(PasswordResetToken::getToken)
                .orElseThrow(() -> new ResourceNotFoundException("No reset token found for user: " + email));
    }
}
