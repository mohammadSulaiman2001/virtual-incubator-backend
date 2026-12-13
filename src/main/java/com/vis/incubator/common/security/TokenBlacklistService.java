package com.vis.incubator.common.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenBlacklistService {

    private static final Logger log = LoggerFactory.getLogger(TokenBlacklistService.class);

    private final Map<String, Instant> blacklistedTokens = new ConcurrentHashMap<>();

    /**
     * Adds a token to the blacklist until its expiration time.
     *
     * @param token          JWT token string
     * @param expirationTime Instant when token naturally expires
     */
    public void blacklistToken(String token, Instant expirationTime) {
        if (token == null || token.isBlank()) {
            return;
        }
        String cleanToken = cleanToken(token);
        Instant expiry = (expirationTime != null) ? expirationTime : Instant.now().plusSeconds(86400);
        blacklistedTokens.put(cleanToken, expiry);
        log.info("Token successfully blacklisted until {}", expiry);
        cleanupExpiredTokens();
    }

    /**
     * Checks if a token has been revoked / blacklisted.
     *
     * @param token JWT token string
     * @return true if blacklisted, false otherwise
     */
    public boolean isBlacklisted(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        String cleanToken = cleanToken(token);
        Instant expiry = blacklistedTokens.get(cleanToken);
        if (expiry == null) {
            return false;
        }
        if (expiry.isBefore(Instant.now())) {
            blacklistedTokens.remove(cleanToken);
            return false;
        }
        return true;
    }

    private String cleanToken(String token) {
        String trimmed = token.trim();
        if (trimmed.startsWith("Bearer ") || trimmed.startsWith("bearer ")) {
            return trimmed.substring(7).trim();
        }
        return trimmed;
    }

    private void cleanupExpiredTokens() {
        Instant now = Instant.now();
        blacklistedTokens.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
    }
}
