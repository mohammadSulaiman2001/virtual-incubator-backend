package com.vis.incubator.common.security;

import com.vis.incubator.modules.staff.model.StaffUser;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final StaffUserRepository staffUserRepository;
    private final TokenBlacklistService tokenBlacklistService;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   UserRepository userRepository,
                                   StaffUserRepository staffUserRepository,
                                   TokenBlacklistService tokenBlacklistService) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.staffUserRepository = staffUserRepository;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String userEmail;

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        jwt = authHeader.substring(7).trim();

        // Check if token has been revoked / blacklisted
        if (tokenBlacklistService.isBlacklisted(jwt)) {
            logger.warn("Revoked/blacklisted JWT token presented: " + jwt);
            filterChain.doFilter(request, response);
            return;
        }

        try {
            userEmail = jwtService.extractUsername(jwt);
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                String realm = null;
                try {
                    realm = jwtService.extractClaim(jwt, claims -> claims.get("realm", String.class));
                } catch (Exception ignored) {
                }

                UserDetails userDetails = null;
                if ("STAFF".equalsIgnoreCase(realm)) {
                    // Strictly route to staff_users
                    Optional<StaffUser> staffUser = staffUserRepository.findByEmail(userEmail);
                    if (staffUser.isPresent()) {
                        userDetails = new CustomUserDetails(staffUser.get());
                    }
                } else if ("ECOSYSTEM".equalsIgnoreCase(realm)) {
                    // Strictly route to users
                    Optional<User> ecosystemUser = userRepository.findByEmail(userEmail);
                    if (ecosystemUser.isPresent()) {
                        userDetails = new CustomUserDetails(ecosystemUser.get());
                    }
                } else {
                    // Fallback for legacy tokens without realm claim
                    Optional<StaffUser> staffUser = staffUserRepository.findByEmail(userEmail);
                    if (staffUser.isPresent()) {
                        userDetails = new CustomUserDetails(staffUser.get());
                    } else {
                        Optional<User> ecosystemUser = userRepository.findByEmail(userEmail);
                        if (ecosystemUser.isPresent()) {
                            userDetails = new CustomUserDetails(ecosystemUser.get());
                        }
                    }
                }

                if (userDetails != null && jwtService.isTokenValid(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception ex) {
            // Log and allow request to proceed unauthenticated, SecurityFilterChain will handle 401/403
            logger.debug("Failed to authenticate JWT token: " + ex.getMessage());
        }

        filterChain.doFilter(request, response);
    }
}
