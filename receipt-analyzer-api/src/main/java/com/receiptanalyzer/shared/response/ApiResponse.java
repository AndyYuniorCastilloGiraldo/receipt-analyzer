package com.receiptanalyzer.shared.response;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;

public record ApiResponse<T>(
        Instant timestamp,
        int status,
        String message,
        T data,
        Map<String, String> errors) {

    public static <T> ApiResponse<T> success(HttpStatus status, String message, T data) {
        return new ApiResponse<>(Instant.now(), status.value(), message, data, Map.of());
    }

    public static ApiResponse<Void> error(
            HttpStatus status,
            String message,
            Map<String, String> errors) {
        return new ApiResponse<>(Instant.now(), status.value(), message, null, errors);
    }
}
