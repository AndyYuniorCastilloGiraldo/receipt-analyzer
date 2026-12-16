package com.receiptanalyzer.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.receiptanalyzer.auth.dto.JwtTokenResponse;
import com.receiptanalyzer.auth.dto.LoginRequest;
import com.receiptanalyzer.auth.dto.RegisterRequest;
import com.receiptanalyzer.auth.dto.RegisterResponse;
import com.receiptanalyzer.auth.dto.EmailActionRequest;
import com.receiptanalyzer.auth.dto.ForgotPasswordRequest;
import com.receiptanalyzer.auth.dto.ResetPasswordRequest;
import com.receiptanalyzer.auth.service.AccountEmailService;
import com.receiptanalyzer.auth.service.AuthService;
import com.receiptanalyzer.shared.constants.ApiRoutes;
import com.receiptanalyzer.shared.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping(ApiRoutes.AUTH)
public class AuthController {

    private final AuthService authService;
    private final AccountEmailService accountEmailService;

    public AuthController(AuthService authService, AccountEmailService accountEmailService) {
        this.authService = authService;
        this.accountEmailService = accountEmailService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new client account")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        RegisterResponse user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        HttpStatus.CREATED,
                        accountEmailService.areEmailFlowsEnabled()
                                ? "Cuenta creada. Revisa tu correo para verificarla antes de iniciar sesión."
                                : "Cuenta creada. Ya puedes iniciar sesión.",
                        user));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password and receive a JWT")
    public ApiResponse<JwtTokenResponse> login(@Valid @RequestBody LoginRequest request) {
        JwtTokenResponse token = authService.login(request);
        return ApiResponse.success(HttpStatus.OK, "Login successful", token);
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify an email address using its one-time token")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@Valid @RequestBody EmailActionRequest request) {
        if (!accountEmailService.verifyEmail(request.token())) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    HttpStatus.BAD_REQUEST,
                    "El enlace de verificación no es válido o ya venció.",
                    java.util.Map.of()));
        }
        return ResponseEntity.ok(ApiResponse.success(
                HttpStatus.OK,
                "Correo verificado. Ya puedes iniciar sesión.",
                null));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request password recovery instructions")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.accepted().body(ApiResponse.success(
                HttpStatus.ACCEPTED,
                accountEmailService.requestPasswordRecovery(request.email()),
                null));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset a password using its one-time token")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        if (request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !accountEmailService.resetPassword(request.token(), request.password())) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    HttpStatus.BAD_REQUEST,
                    "El enlace no es válido o ya venció. Solicita uno nuevo.",
                    java.util.Map.of()));
        }
        return ResponseEntity.ok(ApiResponse.success(
                HttpStatus.OK,
                "Tu contraseña se actualizó. Ya puedes iniciar sesión.",
                null));
    }
}
