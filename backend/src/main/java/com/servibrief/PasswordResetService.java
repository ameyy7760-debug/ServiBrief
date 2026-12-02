package com.servibrief;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetMailService emailService;
    private final PasswordResetRateLimiter rateLimiter;
    private final String frontendUrl;
    private final Duration tokenTtl;
    private final SecurityAuditLogger audit;

    public PasswordResetService(
            UserRepository users,
            PasswordResetTokenRepository tokens,
            PasswordEncoder passwordEncoder,
            PasswordResetMailService emailService,
            PasswordResetRateLimiter rateLimiter,
            SecurityAuditLogger audit,
            @Value("${servibrief.frontend-url:http://localhost:5173}") String frontendUrl,
            @Value("${servibrief.password-reset.token-ttl:PT15M}") Duration tokenTtl) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.rateLimiter = rateLimiter;
        this.audit = audit;
        this.frontendUrl = frontendUrl;
        this.tokenTtl = tokenTtl;
    }

    @Transactional
    public void requestReset(String requestedEmail, String remoteAddress) {
        String email = normalizeEmail(requestedEmail);
        if (!rateLimiter.allow(remoteAddress == null ? "unknown" : remoteAddress, hash(email))) {
            audit.event("password_reset_request", "rate_limited", "redacted");
            return;
        }

        users.findByEmailIgnoreCase(email)
                .filter(TenantEntities.AppUser::isActive)
                .ifPresent(user -> {
                    Instant now = Instant.now();
                    tokens.revokeUnusedByUser(user.getId(), now);
                    String rawToken = generateToken();
                    PasswordResetToken token = new PasswordResetToken();
                    token.setTokenHash(hash(rawToken));
                    token.setUser(user);
                    token.setExpiresAt(now.plus(tokenTtl));
                    tokens.save(token);

                    String resetUrl = frontendUrl.replaceAll("/+$", "")
                            + "/reset-password?token=" + rawToken;
                    emailService.send(user.getEmail(), resetUrl, tokenTtl.toMinutes());
                });
        audit.event("password_reset_request", "accepted", "redacted");
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword, String confirmPassword) {
        if (rawToken == null || rawToken.isBlank()
                || newPassword == null || newPassword.length() < 8
                || !newPassword.equals(confirmPassword)) {
            throw invalidReset();
        }

        PasswordResetToken token = tokens.findByTokenHash(hash(rawToken))
                .filter(value -> value.getUsedAt() == null)
                .filter(value -> value.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(this::invalidReset);
        TenantEntities.AppUser user = token.getUser();
        if (!user.isActive()) throw invalidReset();

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
        Instant now = Instant.now();
        token.setUsedAt(now);
        tokens.revokeUnusedByUser(user.getId(), now);
        tokens.save(token);
        audit.event("password_reset", "success", "redacted");
    }

    static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private ApiException invalidReset() {
        audit.event("password_reset", "failed", "redacted");
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN",
                "The reset link is invalid or has expired.");
    }
}
