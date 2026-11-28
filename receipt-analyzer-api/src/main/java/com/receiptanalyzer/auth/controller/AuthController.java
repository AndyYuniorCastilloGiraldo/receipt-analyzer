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
import com.receiptanalyzer.auth.service.AuthService;
import com.receiptanalyzer.shared.constants.ApiRoutes;
import com.receiptanalyzer.shared.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping(ApiRoutes.AUTH)
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new client account")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        RegisterResponse user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(HttpStatus.CREATED, "Account registered", user));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password and receive a JWT")
    public ApiResponse<JwtTokenResponse> login(@Valid @RequestBody LoginRequest request) {
        JwtTokenResponse token = authService.login(request);
        return ApiResponse.success(HttpStatus.OK, "Login successful", token);
    }
}
