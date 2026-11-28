package com.receiptanalyzer.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.receiptanalyzer.shared.exception.ResourceNotFoundException;
import com.receiptanalyzer.shared.util.EmailNormalizer;
import com.receiptanalyzer.user.dto.UserResponse;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserResponse findByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(EmailNormalizer.normalize(email))
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found."));
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getCreatedAt());
    }
}
