package com.receiptanalyzer.auth.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.receiptanalyzer.shared.util.EmailNormalizer;
import com.receiptanalyzer.user.repository.UserRepository;

@Service
public class ReceiptAnalyzerUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public ReceiptAnalyzerUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findByEmailIgnoreCase(EmailNormalizer.normalize(email))
                .map(user -> org.springframework.security.core.userdetails.User
                        .withUsername(user.getEmail())
                        .password(user.getPasswordHash())
                        .authorities("ROLE_" + user.getRole().name())
                        .disabled(!user.isEmailVerified())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("User credentials are invalid."));
    }
}
