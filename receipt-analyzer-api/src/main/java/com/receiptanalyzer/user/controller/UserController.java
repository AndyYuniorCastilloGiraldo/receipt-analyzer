package com.receiptanalyzer.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.receiptanalyzer.shared.constants.ApiRoutes;
import com.receiptanalyzer.shared.response.ApiResponse;
import com.receiptanalyzer.user.dto.UserResponse;
import com.receiptanalyzer.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping(ApiRoutes.USERS)
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's profile")
    public ApiResponse<UserResponse> getCurrentUser(Authentication authentication) {
        UserResponse user = userService.findByEmail(authentication.getName());
        return ApiResponse.success(HttpStatus.OK, "User profile retrieved", user);
    }
}
