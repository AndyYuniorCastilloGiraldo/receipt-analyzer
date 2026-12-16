package com.receiptanalyzer.shared.exception;

import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import com.google.genai.errors.ApiException;
import com.google.genai.errors.ServerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.ResourceAccessException;
import jakarta.validation.ConstraintViolationException;

import com.receiptanalyzer.shared.response.ApiResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException exception) {
        return error(exception.getStatus(), exception.getMessage(), Map.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException exception) {
        return error(HttpStatus.UNAUTHORIZED, "Invalid email or password", Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidArguments(
            MethodArgumentNotValidException exception) {
        Map<String, String> errors = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        fieldError -> fieldError.getField(),
                        fieldError -> fieldError.getDefaultMessage() == null
                                ? "Invalid value"
                                : fieldError.getDefaultMessage(),
                        (first, duplicate) -> first));
        return error(HttpStatus.BAD_REQUEST, "Request validation failed", errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException exception) {
        Map<String, String> errors = exception.getConstraintViolations().stream()
                .collect(Collectors.toMap(
                        violation -> violation.getPropertyPath().toString(),
                        violation -> violation.getMessage(),
                        (first, duplicate) -> first));
        return error(HttpStatus.BAD_REQUEST, "Request validation failed", errors);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodValidation(
            HandlerMethodValidationException exception) {
        return error(HttpStatus.BAD_REQUEST, "Request validation failed", Map.of());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiResponse<Void>> handleMalformedRequest(Exception exception) {
        return error(HttpStatus.BAD_REQUEST, "Request contains an invalid value", Map.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleResponseStatus(ResponseStatusException exception) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return error(status, exception.getReason() == null ? status.getReasonPhrase() : exception.getReason(),
                Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
        if (isGeminiRateLimited(exception)) {
            LOGGER.warn("Gemini provider rate limited the request; returning HTTP 429");
            return error(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "El servicio de análisis está ocupado. Intenta de nuevo más tarde.",
                    Map.of());
        }
        if (isGeminiUnavailable(exception)) {
            LOGGER.warn("Gemini provider unavailable; returning HTTP 503");
            return error(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de análisis de recibos está temporalmente saturado, intenta de nuevo en unos momentos",
                    Map.of());
        }
        LOGGER.error("Unhandled request error", exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", Map.of());
    }

    private boolean isGeminiRateLimited(Throwable exception) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable cause = exception;
        while (cause != null && visited.add(cause)) {
            if (cause instanceof ApiException apiException
                    && apiException.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private boolean isGeminiUnavailable(Throwable exception) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable cause = exception;
        while (cause != null && visited.add(cause)) {
            if (cause instanceof ServerException) {
                return true;
            }
            if (cause instanceof ApiException apiException
                    && (apiException.code() == HttpStatus.SERVICE_UNAVAILABLE.value()
                            || apiException.code() == HttpStatus.GATEWAY_TIMEOUT.value())) {
                return true;
            }
            if (cause instanceof SocketTimeoutException
                    || cause instanceof HttpTimeoutException
                    || cause instanceof InterruptedIOException
                    || cause instanceof TimeoutException
                    || cause instanceof ResourceAccessException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private ResponseEntity<ApiResponse<Void>> error(
            HttpStatus status,
            String message,
            Map<String, String> errors) {
        return ResponseEntity.status(status).body(ApiResponse.error(status, message, errors));
    }
}
