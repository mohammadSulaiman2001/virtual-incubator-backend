package com.vis.incubator.modules.auth.service;

import com.vis.incubator.common.exception.InvalidTokenException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.common.security.CustomUserDetails;
import com.vis.incubator.common.security.JwtService;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.auth.dto.SendOtpRequest;
import com.vis.incubator.modules.auth.dto.SendOtpResponse;
import com.vis.incubator.modules.auth.dto.VerifyOtpRequest;
import com.vis.incubator.modules.auth.dto.VerifyOtpResponse;
import com.vis.incubator.modules.auth.model.OtpChannel;
import com.vis.incubator.modules.auth.model.OtpPurpose;
import com.vis.incubator.modules.auth.model.OtpToken;
import com.vis.incubator.modules.auth.repository.OtpTokenRepository;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class OtpServiceImpl implements OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpServiceImpl.class);

    private final OtpTokenRepository otpTokenRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final WhatsAppService whatsAppService;
    private final JwtService jwtService;
    private final MessageService messageService;
    private final SecureRandom secureRandom = new SecureRandom();

    public OtpServiceImpl(OtpTokenRepository otpTokenRepository,
                          UserRepository userRepository,
                          EmailService emailService,
                          WhatsAppService whatsAppService,
                          JwtService jwtService,
                          MessageService messageService) {
        this.otpTokenRepository = otpTokenRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.whatsAppService = whatsAppService;
        this.jwtService = jwtService;
        this.messageService = messageService;
    }

    @Override
    @Transactional
    public SendOtpResponse sendOtp(SendOtpRequest request, String acceptLanguage) {
        String cleanIdentifier = request.identifier().trim();
        OtpChannel channel = request.channel();
        OtpPurpose purpose = request.getEffectivePurpose();

        // Generate cryptographically secure 6-digit OTP code
        String otpCode = String.format("%06d", secureRandom.nextInt(1_000_000));
        Instant expiresAt = Instant.now().plus(10, ChronoUnit.MINUTES);

        // Save OTP token record
        OtpToken otpToken = new OtpToken(cleanIdentifier, otpCode, channel, purpose, expiresAt);
        otpTokenRepository.save(otpToken);

        // Find associated user to enrich notification if available
        Optional<User> userOpt = findUserByIdentifier(cleanIdentifier);
        String recipientName = userOpt.map(User::getFirstName).orElse("User");

        if (channel == OtpChannel.EMAIL) {
            String targetEmail = cleanIdentifier.contains("@")
                    ? cleanIdentifier.toLowerCase()
                    : userOpt.map(User::getEmail).orElse(cleanIdentifier);
            emailService.sendOtpEmail(targetEmail, recipientName, otpCode, acceptLanguage);
        } else if (channel == OtpChannel.WHATSAPP) {
            String targetPhone = !cleanIdentifier.contains("@")
                    ? cleanIdentifier
                    : userOpt.map(User::getPhoneNumber).orElse(cleanIdentifier);
            whatsAppService.sendOtp(targetPhone, otpCode, acceptLanguage);
        }

        log.info("Dispatched OTP code [{}] via {} to identifier [{}] for purpose [{}]",
                otpCode, channel, cleanIdentifier, purpose);

        return new SendOtpResponse(
                true,
                cleanIdentifier,
                channel,
                purpose,
                messageService.getMessage("auth.otp.sent_success")
        );
    }

    @Override
    @Transactional
    public VerifyOtpResponse verifyOtp(VerifyOtpRequest request, String acceptLanguage) {
        String cleanIdentifier = request.identifier().trim();
        String otpCode = request.otpCode().trim();
        OtpPurpose purpose = request.getEffectivePurpose();
        OtpChannel channel = request.channel();

        // 1. Locate the latest unused OTP token matching identifier and purpose (and channel if specified)
        OtpToken token = findActiveToken(cleanIdentifier, channel, purpose)
                .orElseThrow(() -> new InvalidTokenException(messageService.getMessage("auth.otp.invalid")));

        // 2. Expiration validation
        if (token.isExpired()) {
            throw new InvalidTokenException(messageService.getMessage("auth.otp.expired"));
        }

        // 3. Code match validation
        if (!token.getOtpCode().equals(otpCode)) {
            throw new InvalidTokenException(messageService.getMessage("auth.otp.invalid"));
        }

        // 4. Mark token as consumed
        token.setUsed(true);
        otpTokenRepository.save(token);

        // 5. Locate associated user
        User user = findUserByIdentifier(token.getIdentifier())
                .or(() -> findUserByIdentifier(cleanIdentifier))
                .orElseThrow(() -> new ResourceNotFoundException("User not found for identifier: " + cleanIdentifier));

        // 6. Update verification flags based on verification channel
        if (token.getChannel() == OtpChannel.EMAIL) {
            user.setEmailVerified(true);
        } else if (token.getChannel() == OtpChannel.WHATSAPP) {
            user.setWhatsappVerified(true);
        }

        // 7. Transition account status:
        // When verifying OTP for REGISTRATION via EMAIL or WHATSAPP, auto-transition to ACTIVE
        if (purpose == OtpPurpose.REGISTRATION) {
            if (user.getStatus() == AccountStatus.PENDING_VERIFICATION ||
                    user.getStatus() == AccountStatus.PENDING_EMAIL_VERIFICATION) {
                user.setStatus(AccountStatus.ACTIVE);
            }
        }
        userRepository.save(user);

        log.info("OTP verified successfully for user id: {}, email: {}, channel: {}, new status: {}",
                user.getId(), user.getEmail(), token.getChannel(), user.getStatus());

        // 8. Generate JWT access token if user is ACTIVE so they don't have to log in twice
        String jwtToken = null;
        if (user.getStatus() == AccountStatus.ACTIVE) {
            CustomUserDetails userDetails = new CustomUserDetails(user);
            Map<String, Object> extraClaims = new HashMap<>();
            extraClaims.put("userId", user.getId());
            extraClaims.put("role", user.getRole().name());
            extraClaims.put("email", user.getEmail());
            extraClaims.put("realm", "ECOSYSTEM");
            if (user.getEmployerVenture() != null) {
                extraClaims.put("employerVentureId", user.getEmployerVenture().getId());
            }
            jwtToken = jwtService.generateToken(userDetails, extraClaims);
        }

        return new VerifyOtpResponse(
                true,
                messageService.getMessage("auth.otp.verified_success"),
                jwtToken,
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public String getLatestOtpForIdentifier(String identifier) {
        String clean = identifier.trim();
        return otpTokenRepository.findFirstByIdentifierOrderByCreatedAtDesc(clean)
                .map(OtpToken::getOtpCode)
                .orElseThrow(() -> new ResourceNotFoundException("No OTP found for identifier: " + clean));
    }

    private Optional<OtpToken> findActiveToken(String identifier, OtpChannel channel, OtpPurpose purpose) {
        if (channel != null) {
            Optional<OtpToken> direct = otpTokenRepository.findTopByIdentifierAndChannelAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(
                    identifier, channel, purpose);
            if (direct.isPresent()) {
                return direct;
            }
        } else {
            Optional<OtpToken> direct = otpTokenRepository.findTopByIdentifierAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(
                    identifier, purpose);
            if (direct.isPresent()) {
                return direct;
            }
        }

        // Check if identifier is email/phone of a known user and find token under corresponding alternate
        Optional<User> userOpt = findUserByIdentifier(identifier);
        if (userOpt.isPresent()) {
            User u = userOpt.get();
            if (u.getEmail() != null && !u.getEmail().equalsIgnoreCase(identifier)) {
                Optional<OtpToken> byEmail = (channel != null)
                        ? otpTokenRepository.findTopByIdentifierAndChannelAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(u.getEmail(), channel, purpose)
                        : otpTokenRepository.findTopByIdentifierAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(u.getEmail(), purpose);
                if (byEmail.isPresent()) {
                    return byEmail;
                }
            }
            if (u.getPhoneNumber() != null && !u.getPhoneNumber().equals(identifier)) {
                Optional<OtpToken> byPhone = (channel != null)
                        ? otpTokenRepository.findTopByIdentifierAndChannelAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(u.getPhoneNumber(), channel, purpose)
                        : otpTokenRepository.findTopByIdentifierAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(u.getPhoneNumber(), purpose);
                if (byPhone.isPresent()) {
                    return byPhone;
                }
            }
        }

        return Optional.empty();
    }

    private Optional<User> findUserByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String trimmed = identifier.trim();
        if (trimmed.contains("@")) {
            return userRepository.findByEmail(trimmed.toLowerCase());
        }
        Optional<User> byPhone = userRepository.findByPhoneNumber(trimmed);
        if (byPhone.isPresent()) {
            return byPhone;
        }
        return userRepository.findByEmail(trimmed.toLowerCase());
    }
}

