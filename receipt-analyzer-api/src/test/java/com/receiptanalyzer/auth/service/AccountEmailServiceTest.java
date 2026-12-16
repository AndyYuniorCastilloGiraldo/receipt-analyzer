package com.receiptanalyzer.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.receiptanalyzer.auth.entity.EmailActionTokenType;
import com.receiptanalyzer.auth.repository.EmailActionTokenRepository;
import com.receiptanalyzer.notification.email.ReceiptlyMailService;
import com.receiptanalyzer.user.repository.UserRepository;

class AccountEmailServiceTest {

    private static final String GENERIC_MESSAGE =
            "Si el correo está asociado a una cuenta, recibirás instrucciones para recuperar el acceso.";

    private UserRepository userRepository;
    private EmailActionTokenService tokenService;
    private ReceiptlyMailService mailService;
    private AccountEmailService accountEmailService;

    @BeforeEach
    void setUp() {
        userRepository = org.mockito.Mockito.mock(UserRepository.class);
        EmailActionTokenRepository tokenRepository = org.mockito.Mockito.mock(EmailActionTokenRepository.class);
        tokenService = org.mockito.Mockito.mock(EmailActionTokenService.class);
        mailService = org.mockito.Mockito.mock(ReceiptlyMailService.class);
        PasswordEncoder passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        accountEmailService = new AccountEmailService(
                userRepository,
                tokenRepository,
                tokenService,
                mailService,
                passwordEncoder,
                true);
    }

    @Test
    void passwordRecoveryUsesSameResponseForUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        assertEquals(GENERIC_MESSAGE, accountEmailService.requestPasswordRecovery(" Unknown@Example.com "));
        verify(tokenService, never()).issue(any(), any(EmailActionTokenType.class));
        verify(mailService, never()).sendPasswordRecoveryEmail(any(), any(), any(), any());
    }

    @Test
    void passwordRecoveryDoesNotSendDuplicateDuringCooldown() {
        var user = new com.receiptanalyzer.user.entity.User();
        user.setEmail("client@example.com");
        user.setFullName("Receipt Client");
        when(userRepository.findByEmailIgnoreCase("client@example.com")).thenReturn(Optional.of(user));
        when(tokenService.issue(user, EmailActionTokenType.PASSWORD_RESET)).thenReturn(null);

        assertEquals(GENERIC_MESSAGE, accountEmailService.requestPasswordRecovery("client@example.com"));
        verify(mailService, never()).sendPasswordRecoveryEmail(any(), any(), any(), any());
    }
}
