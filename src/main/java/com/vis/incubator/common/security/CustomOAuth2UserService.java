package com.vis.incubator.common.security;

import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.AuthProvider;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private static final Logger log = LoggerFactory.getLogger(CustomOAuth2UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomOAuth2UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        processOAuth2User(userRequest, oAuth2User);
        return oAuth2User;
    }

    private void processOAuth2User(OAuth2UserRequest userRequest, OAuth2User oAuth2User) {
        String email = oAuth2User.getAttribute("email");
        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException("Email not found from OAuth2 provider");
        }

        String cleanEmail = email.trim().toLowerCase();
        String givenName = oAuth2User.getAttribute("given_name");
        String familyName = oAuth2User.getAttribute("family_name");
        String name = oAuth2User.getAttribute("name");
        String providerId = oAuth2User.getAttribute("sub");

        if (givenName == null && name != null) {
            String[] parts = name.split(" ", 2);
            givenName = parts[0];
            familyName = (parts.length > 1) ? parts[1] : "";
        }
        if (givenName == null) givenName = "Google";
        if (familyName == null) familyName = "User";

        final String finalGivenName = givenName;
        final String finalFamilyName = familyName;

        userRepository.findByEmail(cleanEmail).ifPresentOrElse(
                user -> {
                    if (!user.isEmailVerified()) {
                        user.setEmailVerified(true);
                        if (user.getStatus() == AccountStatus.PENDING_EMAIL_VERIFICATION) {
                            user.setStatus((user.getRole() == Role.LEARNER || user.getRole() == Role.PRACTITIONER)
                                    ? AccountStatus.ACTIVE
                                    : AccountStatus.PENDING_MANAGER_APPROVAL);
                        }
                    }
                    if (user.getProviderId() == null) {
                        user.setProviderId(providerId);
                        user.setAuthProvider(AuthProvider.GOOGLE);
                    }
                    userRepository.save(user);
                    log.info("Existing user logged in via OAuth2: {}", cleanEmail);
                },
                () -> {
                    User newUser = new User(
                            cleanEmail,
                            passwordEncoder.encode(UUID.randomUUID().toString()),
                            finalGivenName,
                            finalFamilyName,
                            null,
                            Role.LEARNER,
                            AccountStatus.ACTIVE
                    );
                    newUser.setEmailVerified(true);
                    newUser.setAuthProvider(AuthProvider.GOOGLE);
                    newUser.setProviderId(providerId);
                    userRepository.save(newUser);
                    log.info("Created new user via Google OAuth2: {}", cleanEmail);
                }
        );
    }
}
