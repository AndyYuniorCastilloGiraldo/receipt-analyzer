package com.receiptanalyzer.auth.service;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.receiptanalyzer.auth.entity.EmailActionToken;
import com.receiptanalyzer.auth.entity.EmailActionTokenType;
import com.receiptanalyzer.auth.repository.EmailActionTokenRepository;
import com.receiptanalyzer.notification.email.ReceiptlyMailService;
import com.receiptanalyzer.shared.util.EmailNormalizer;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.repository.UserRepository;

@Service
public class AccountEmailService {

    private static final String GENERIC_RECOVERY_MESSAGE =
            "Si el correo está asociado a una cuenta, recibirás instrucciones para recuperar el acceso.";

    private final UserRepository userRepository;
    private final EmailActionTokenRepository tokenRepository;
    private final EmailActionTokenService tokenService;
    private final ReceiptlyMailService mailService;
    private final PasswordEncoder passwordEncoder;
    private final boolean emailFlowsEnabled;

    public AccountEmailService(
            UserRepository userRepository,
            EmailActionTokenRepository tokenRepository,
            EmailActionTokenService tokenService,
            ReceiptlyMailService mailService,
            PasswordEncoder passwordEncoder,
            @Value("${app.mail.enabled:false}") boolean emailFlowsEnabled) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.tokenService = tokenService;
        this.mailService = mailService;
        this.passwordEncoder = passwordEncoder;
        this.emailFlowsEnabled = emailFlowsEnabled;
    }

    public boolean areEmailFlowsEnabled() {
        return emailFlowsEnabled;
    }

    @Transactional
    public void sendVerification(User user) {
        if (!emailFlowsEnabled) {
            user.setEmailVerified(true);
            return;
        }
        user.setEmailVerified(false);
        String rawToken = tokenService.issue(user, EmailActionTokenType.VERIFICATION);
        if (rawToken != null) {
            mailService.sendVerificationEmail(
                    user.getEmail(),
                    user.getFullName(),
                    "/auth/verify-email",
                    rawToken);
        }
    }

    @Transactional
    public boolean verifyEmail(String rawToken) {
        EmailActionToken token = tokenService.consume(rawToken, EmailActionTokenType.VERIFICATION);
        if (token == null) {
            return false;
        }
        token.getUser().setEmailVerified(true);
        return true;
    }

    @Transactional
    public String requestPasswordRecovery(String emailAddress) {
        if (!emailFlowsEnabled) {
            return GENERIC_RECOVERY_MESSAGE;
        }
        User user = userRepository.findByEmailIgnoreCase(EmailNormalizer.normalize(emailAddress))
                .orElse(null);
        if (user == null) {
            return GENERIC_RECOVERY_MESSAGE;
        }

        String rawToken = tokenService.issue(user, EmailActionTokenType.PASSWORD_RESET);
        if (rawToken != null) {
            mailService.sendPasswordRecoveryEmail(
                    user.getEmail(),
                    user.getFullName(),
                    "/auth/reset-password",
                    rawToken);
        }
        return GENERIC_RECOVERY_MESSAGE;
    }

    @Transactional
    public boolean resetPassword(String rawToken, String newPassword) {
        if (!emailFlowsEnabled
                || newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            return false;
        }
        EmailActionToken token = tokenService.consume(rawToken, EmailActionTokenType.PASSWORD_RESET);
        if (token == null) {
            return false;
        }
        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        tokenRepository.deleteAllByUser_IdAndType(user.getId(), EmailActionTokenType.VERIFICATION);
        tokenRepository.deleteAllByUser_IdAndType(user.getId(), EmailActionTokenType.PASSWORD_RESET);
        mailService.sendPasswordChangedConfirmation(user.getEmail(), user.getFullName());
        return true;
    }

}
