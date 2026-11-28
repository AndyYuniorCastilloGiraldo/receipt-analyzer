package com.receiptanalyzer.auth.dto;

import java.time.Instant;

public record JwtTokenResponse(String accessToken, String tokenType, Instant expiresAt) {
}
