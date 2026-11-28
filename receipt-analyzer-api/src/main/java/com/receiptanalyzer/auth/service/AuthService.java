package com.receiptanalyzer.auth.service;

import com.receiptanalyzer.auth.dto.JwtTokenResponse;
import com.receiptanalyzer.auth.dto.LoginRequest;
import com.receiptanalyzer.auth.dto.RegisterRequest;
import com.receiptanalyzer.auth.dto.RegisterResponse;

public interface AuthService {

    RegisterResponse register(RegisterRequest request);

    JwtTokenResponse login(LoginRequest request);
}
