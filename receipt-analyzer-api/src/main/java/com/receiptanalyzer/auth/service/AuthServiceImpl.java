package com.receiptanalyzer.auth.service;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.receiptanalyzer.auth.dto.JwtTokenResponse;
import com.receiptanalyzer.auth.dto.LoginRequest;
import com.receiptanalyzer.auth.dto.RegisterRequest;
import com.receiptanalyzer.auth.dto.RegisterResponse;
import com.receiptanalyzer.shared.exception.BusinessException;
import com.receiptanalyzer.shared.util.EmailNormalizer;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.entity.UserRole;
import com.receiptanalyzer.user.repository.UserRepository;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String GMAIL_SUFFIX = "@gmail.com";
    private static final String GMAIL_REGISTRATION_MESSAGE =
            "Solo se permiten cuentas de correo Gmail (@gmail.com)";
    private static final Pattern VALID_GMAIL_ADDRESS = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@gmail\\.com$",
            Pattern.CASE_INSENSITIVE);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final ObjectProvider<JwtService> jwtServiceProvider;
    private final AccountEmailService accountEmailService;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            ObjectProvider<JwtService> jwtServiceProvider,
            AccountEmailService accountEmailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtServiceProvider = jwtServiceProvider;
        this.accountEmailService = accountEmailService;
    }

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String email = EmailNormalizer.normalize(request.email());
        if (!email.endsWith(GMAIL_SUFFIX)) {
            throw new BusinessException(GMAIL_REGISTRATION_MESSAGE, HttpStatus.BAD_REQUEST);
        }
        String localPart = email.substring(0, email.length() - GMAIL_SUFFIX.length());
        if (!VALID_GMAIL_ADDRESS.matcher(email).matches()
                || localPart.startsWith(".")
                || localPart.endsWith(".")
                || localPart.contains("..")) {
            throw new BusinessException("Ingresa un correo electrónico válido.", HttpStatus.BAD_REQUEST);
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(
                    "Password must not exceed 72 UTF-8 bytes.",
                    HttpStatus.BAD_REQUEST);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw duplicateRegistrationResponse();
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.CLIENTE);

        try {
            User savedUser = userRepository.saveAndFlush(user);
            accountEmailService.sendVerification(savedUser);
            return new RegisterResponse(
                    savedUser.getId(),
                    savedUser.getFullName(),
                    savedUser.getEmail(),
                    savedUser.getRole(),
                    savedUser.getCreatedAt());
        } catch (DataIntegrityViolationException exception) {
            throw duplicateRegistrationResponse();
        }
    }

    @Override
    public JwtTokenResponse login(LoginRequest request) {
        JwtService jwtService = jwtServiceProvider.getIfAvailable();
        if (jwtService == null) {
            throw new BusinessException(
                    "JWT authentication is not configured. Set JWT_ENABLED and JWT_SECRET.",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        String email = EmailNormalizer.normalize(request.email());
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        return jwtService.issueToken(
                authentication.getName(),
                authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList());
    }

    private BusinessException duplicateRegistrationResponse() {
        return new BusinessException(
                "No se pudo completar el registro. Revisa los datos o intenta iniciar sesión.",
                HttpStatus.BAD_REQUEST);
    }
}
