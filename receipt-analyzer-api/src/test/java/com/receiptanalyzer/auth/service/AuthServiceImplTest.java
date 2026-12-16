package com.receiptanalyzer.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.receiptanalyzer.auth.dto.JwtTokenResponse;
import com.receiptanalyzer.auth.dto.LoginRequest;
import com.receiptanalyzer.auth.dto.RegisterRequest;
import com.receiptanalyzer.shared.exception.BusinessException;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.entity.UserRole;
import com.receiptanalyzer.user.repository.UserRepository;

import static org.mockito.Mockito.mock;

class AuthServiceImplTest {

    private UserRepository userRepository;
    private AuthenticationManager authenticationManager;
    private ObjectProvider<JwtService> jwtServiceProvider;
    private JwtService jwtService;
    private BCryptPasswordEncoder passwordEncoder;
    private AuthServiceImpl authService;
    private AccountEmailService accountEmailService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        userRepository = mock(UserRepository.class);
        authenticationManager = mock(AuthenticationManager.class);
        jwtServiceProvider = mock(ObjectProvider.class);
        jwtService = mock(JwtService.class);
        accountEmailService = mock(AccountEmailService.class);
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthServiceImpl(
                userRepository,
                passwordEncoder,
                authenticationManager,
                jwtServiceProvider,
                accountEmailService);
    }

    @Test
    void registerNormalizesGmailEmailHashesPasswordAndAssignsClientRole() {
        when(userRepository.existsByEmailIgnoreCase("client@gmail.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });

        var response = authService.register(new RegisterRequest(
                "  Receipt Client ",
                " Client@Gmail.com ",
                "StrongPass123!"));

        assertEquals(42L, response.id());
        assertEquals("Receipt Client", response.fullName());
        assertEquals("client@gmail.com", response.email());
        assertEquals(UserRole.CLIENTE, response.role());

        var userCaptor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(userCaptor.capture());
        User persistedUser = userCaptor.getValue();
        assertTrue(passwordEncoder.matches("StrongPass123!", persistedUser.getPasswordHash()));
        assertEquals(UserRole.CLIENTE, persistedUser.getRole());
    }

    @Test
    void registerRejectsNonGmailAndLookalikeDomainsBeforePersistence() {
        for (String email : List.of(
                "user@hotmail.com",
                "user@yahoo.com",
                "user@gmail.com.otro.com")) {
            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> authService.register(new RegisterRequest(
                            "Receipt Client",
                            email,
                            "StrongPass123!")));

            assertEquals(400, exception.getStatus().value());
            assertEquals(
                    "Solo se permiten cuentas de correo Gmail (@gmail.com)",
                    exception.getMessage());
        }

        verify(userRepository, never()).existsByEmailIgnoreCase(any());
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerRejectsAnEmailThatAlreadyExistsWithoutConfirmingItIsRegistered() {
        when(userRepository.existsByEmailIgnoreCase("client@gmail.com")).thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class, () -> authService.register(new RegisterRequest(
                "Receipt Client",
                "client@gmail.com",
                "StrongPass123!")));

        assertEquals(
                "No se pudo completar el registro. Revisa los datos o intenta iniciar sesión.",
                exception.getMessage());
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void loginAuthenticatesAndIssuesJwtWithClientAuthority() {
        when(jwtServiceProvider.getIfAvailable()).thenReturn(jwtService);
        when(authenticationManager.authenticate(any())).thenReturn(
                new UsernamePasswordAuthenticationToken(
                        "client@example.com",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_CLIENTE"))));
        JwtTokenResponse expectedToken = new JwtTokenResponse("signed-token", "Bearer", null);
        when(jwtService.issueToken("client@example.com", List.of("ROLE_CLIENTE"))).thenReturn(expectedToken);

        JwtTokenResponse result = authService.login(new LoginRequest(
                " Client@Example.com ",
                "StrongPass123!"));

        assertEquals(expectedToken, result);
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtService).issueToken("client@example.com", List.of("ROLE_CLIENTE"));
    }

    @Test
    void loginFailsClearlyWhenJwtIsNotConfigured() {
        when(jwtServiceProvider.getIfAvailable()).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.login(new LoginRequest("client@example.com", "StrongPass123!")));

        assertEquals(503, exception.getStatus().value());
        verify(authenticationManager, never()).authenticate(any());
    }
}
