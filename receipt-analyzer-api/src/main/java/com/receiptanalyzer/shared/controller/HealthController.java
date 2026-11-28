package com.receiptanalyzer.shared.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.receiptanalyzer.shared.response.ApiResponse;

@RestController
public class HealthController {

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.success(HttpStatus.OK, "Service is running", Map.of("status", "UP"));
    }
}
