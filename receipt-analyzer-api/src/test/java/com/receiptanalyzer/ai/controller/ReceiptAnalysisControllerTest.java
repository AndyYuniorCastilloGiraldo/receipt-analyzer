package com.receiptanalyzer.ai.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import com.google.genai.errors.ServerException;
import com.receiptanalyzer.ai.service.ReceiptAnalysisService;
import com.receiptanalyzer.ai.service.ReceiptAnalysisWorkflowService;
import com.receiptanalyzer.shared.exception.GlobalExceptionHandler;
import com.receiptanalyzer.shared.response.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class ReceiptAnalysisControllerTest {

    @Test
    void mapsGeminiServerExceptionToServiceUnavailable() {
        ReceiptAnalysisController controller = new ReceiptAnalysisController(
                mock(ReceiptAnalysisService.class),
                mock(ReceiptAnalysisWorkflowService.class));

        ResponseEntity<ApiResponse<Void>> response = controller.handleGeminiServerException(
                new ServerException(503, "UNAVAILABLE", "Provider unavailable"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(
                "El servicio de análisis de recibos está temporalmente saturado, intenta de nuevo en unos momentos",
                response.getBody().message());
    }

    @Test
    void mapsGeminiRateLimitToTooManyRequests() {
        ResponseEntity<ApiResponse<Void>> response = new GlobalExceptionHandler().handleUnexpected(
                new ServerException(429, "RESOURCE_EXHAUSTED", "Provider rate limited"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertEquals(
                "El servicio de análisis está ocupado. Intenta de nuevo más tarde.",
                response.getBody().message());
    }
}
