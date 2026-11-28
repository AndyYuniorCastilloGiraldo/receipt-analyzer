package com.receiptanalyzer.auth.dto;

import java.time.Instant;

import com.receiptanalyzer.user.entity.UserRole;

public record RegisterResponse(
        Long id,
        String fullName,
        String email,
        UserRole role,
        Instant createdAt) {
}
