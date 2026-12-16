package com.receiptanalyzer.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.receiptanalyzer.auth.entity.EmailActionToken;
import com.receiptanalyzer.auth.entity.EmailActionTokenType;
import com.receiptanalyzer.auth.repository.EmailActionTokenRepository;
import com.receiptanalyzer.user.entity.User;

class EmailActionTokenServiceTest {

    private EmailActionTokenRepository tokenRepository;
    private EmailActionTokenService tokenService;

    @BeforeEach
    void setUp() {
        tokenRepository = org.mockito.Mockito.mock(EmailActionTokenRepository.class);
        tokenService = new EmailActionTokenService(tokenRepository);
    }

    @Test
    void issueStoresOnlyTokenHashAndSetsVerificationExpiry() {
        User user = new User();
        user.setId(17L);
        when(tokenRepository.countRecentUsableTokens(
                eq(17L),
                eq(EmailActionTokenType.VERIFICATION),
                any(Instant.class),
                any(Instant.class))).thenReturn(0L);

        String rawToken = tokenService.issue(user, EmailActionTokenType.VERIFICATION);
        var savedToken = org.mockito.ArgumentCaptor.forClass(EmailActionToken.class);
        verify(tokenRepository).save(savedToken.capture());
        EmailActionToken persisted = savedToken.getValue();

        assertNotNull(rawToken);
        assertEquals(43, rawToken.length());
        assertNotEquals(rawToken, persisted.getTokenHash());
        assertTrue(persisted.getTokenHash().matches("[0-9a-f]{64}"));
        assertTrue(persisted.getExpiresAt().isAfter(Instant.now().plusSeconds(86_390)));
        assertTrue(persisted.getExpiresAt().isBefore(Instant.now().plusSeconds(86_410)));
    }

    @Test
    void issueHonorsCooldownWithoutCreatingAnotherToken() {
        User user = new User();
        user.setId(17L);
        when(tokenRepository.countRecentUsableTokens(
                eq(17L),
                eq(EmailActionTokenType.PASSWORD_RESET),
                any(Instant.class),
                any(Instant.class))).thenReturn(1L);

        assertNull(tokenService.issue(user, EmailActionTokenType.PASSWORD_RESET));
        verify(tokenRepository, never()).save(any(EmailActionToken.class));
    }

    @Test
    void consumeLocksTheHashedTokenAndMarksItUsed() {
        String rawToken = "one-time-secret";
        EmailActionToken persisted = new EmailActionToken();
        when(tokenRepository.findUsableTokenForUpdate(
                anyString(),
                eq(EmailActionTokenType.PASSWORD_RESET),
                any(Instant.class))).thenReturn(Optional.of(persisted));

        EmailActionToken consumed = tokenService.consume(rawToken, EmailActionTokenType.PASSWORD_RESET);
        var hashCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(tokenRepository).findUsableTokenForUpdate(
                hashCaptor.capture(),
                eq(EmailActionTokenType.PASSWORD_RESET),
                any(Instant.class));

        assertNotNull(consumed);
        assertNotEquals(rawToken, hashCaptor.getValue());
        assertTrue(hashCaptor.getValue().matches("[0-9a-f]{64}"));
        assertNotNull(consumed.getConsumedAt());
    }

    @Test
    void consumeRejectsBlankTokensBeforeRepositoryLookup() {
        assertNull(tokenService.consume("  ", EmailActionTokenType.VERIFICATION));
        verify(tokenRepository, never()).findUsableTokenForUpdate(
                anyString(),
                any(EmailActionTokenType.class),
                any(Instant.class));
    }
}
