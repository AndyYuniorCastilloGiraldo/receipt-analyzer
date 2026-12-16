package com.receiptanalyzer.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.receiptanalyzer.auth.entity.EmailActionToken;
import com.receiptanalyzer.auth.entity.EmailActionTokenType;
import com.receiptanalyzer.auth.repository.EmailActionTokenRepository;
import com.receiptanalyzer.user.entity.User;

@Service
public class EmailActionTokenService {

    private static final Duration VERIFICATION_LIFETIME = Duration.ofHours(24);
    private static final Duration RESET_LIFETIME = Duration.ofMinutes(30);
    private static final Duration RESEND_COOLDOWN = Duration.ofMinutes(1);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final EmailActionTokenRepository tokenRepository;

    public EmailActionTokenService(EmailActionTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public String issue(User user, EmailActionTokenType type) {
        Instant now = Instant.now();
        if (tokenRepository.countRecentUsableTokens(
                user.getId(),
                type,
                now.minus(RESEND_COOLDOWN),
                now) > 0) {
            return null;
        }

        tokenRepository.deleteAllByUser_IdAndType(user.getId(), type);
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        EmailActionToken token = new EmailActionToken();
        token.setTokenHash(hash(rawToken));
        token.setType(type);
        token.setUser(user);
        token.setExpiresAt(now.plus(type == EmailActionTokenType.VERIFICATION
                ? VERIFICATION_LIFETIME
                : RESET_LIFETIME));
        tokenRepository.save(token);
        return rawToken;
    }

    @Transactional
    public EmailActionToken consume(String rawToken, EmailActionTokenType type) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > 256) {
            return null;
        }
        EmailActionToken token = tokenRepository.findUsableTokenForUpdate(hash(rawToken), type, Instant.now())
                .orElse(null);
        if (token != null) {
            token.setConsumedAt(Instant.now());
        }
        return token;
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required to secure account action tokens.", exception);
        }
    }
}
