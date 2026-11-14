package com.vis.incubator.modules.staff.service;

import com.vis.incubator.common.security.CustomUserDetails;
import com.vis.incubator.common.security.JwtService;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.auth.dto.AuthResponse;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.staff.model.StaffStatus;
import com.vis.incubator.modules.staff.model.StaffUser;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class StaffAuthService {

    private static final Logger log = LoggerFactory.getLogger(StaffAuthService.class);

    private final StaffUserRepository staffUserRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MessageService messageService;

    public StaffAuthService(StaffUserRepository staffUserRepository,
                            UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            JwtService jwtService,
                            MessageService messageService) {
        this.staffUserRepository = staffUserRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.messageService = messageService;
    }

    /**
     * Authenticates internal staff (ADMIN, MANAGER) strictly against staff_users.
     * Rejects ecosystem users attempting to authenticate here with 401 Unauthorized.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();

        Optional<StaffUser> staffOpt = staffUserRepository.findByEmail(cleanEmail);
        if (staffOpt.isEmpty()) {
            if (userRepository.existsByEmail(cleanEmail)) {
                log.warn("Ecosystem user [{}] attempted to login at internal staff portal", cleanEmail);
                throw new BadCredentialsException(messageService.getMessageWithDefault(
                        "auth.staff.ecosystem_not_allowed",
                        "Unauthorized: Ecosystem users cannot access internal staff portal"
                ));
            }
            throw new BadCredentialsException(messageService.getMessage("auth.login.bad_credentials"));
        }

        StaffUser staffUser = staffOpt.get();

        if (!passwordEncoder.matches(request.password(), staffUser.getPassword())) {
            throw new BadCredentialsException(messageService.getMessage("auth.login.bad_credentials"));
        }

        if (staffUser.getStatus() != StaffStatus.ACTIVE) {
            throw new DisabledException(messageService.getMessageWithDefault(
                    "auth.account.deactivated",
                    "Your account has been deactivated. Please contact an administrator."
            ));
        }

        // Generate JWT token with claim realm: "STAFF" and ROLE_ADMIN or ROLE_MANAGER
        CustomUserDetails userDetails = new CustomUserDetails(staffUser);
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", staffUser.getId());
        extraClaims.put("role", staffUser.getRole().name());
        extraClaims.put("email", staffUser.getEmail());
        extraClaims.put("realm", "STAFF");
        extraClaims.put("firstName", staffUser.getFirstName());
        extraClaims.put("lastName", staffUser.getLastName());

        String jwtToken = jwtService.generateToken(userDetails, extraClaims);

        log.info("Staff user authenticated successfully: {} [role={}, realm=STAFF]",
                staffUser.getEmail(), staffUser.getRole());

        return AuthResponse.of(
                jwtToken,
                staffUser.getId(),
                staffUser.getEmail(),
                staffUser.getRole().name(),
                AccountStatus.ACTIVE,
                messageService.getMessage("auth.login.success")
        );
    }
}

