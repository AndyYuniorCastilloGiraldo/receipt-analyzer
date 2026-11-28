package com.receiptanalyzer.shared.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.SocketTimeoutException;

import com.google.genai.errors.ServerException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.receiptanalyzer.shared.response.ApiResponse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsWrappedGemini503ToServiceUnavailable() {
        RuntimeException exception = new RuntimeException(
                "Gemini call failed",
                new ServerException(503, "UNAVAILABLE", "Provider unavailable"));

        ResponseEntity<ApiResponse<Void>> response = handler.handleUnexpected(exception);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(
                "El servicio de análisis de recibos está temporalmente saturado, intenta de nuevo en unos momentos",
                response.getBody().message());
    }

    @Test
    void mapsProviderTimeoutToServiceUnavailable() {
        RuntimeException exception = new RuntimeException(
                "Gemini call failed",
                new SocketTimeoutException("Provider timed out"));

        ResponseEntity<ApiResponse<Void>> response = handler.handleUnexpected(exception);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
    }

    @Test
    void leavesUnrelatedUnexpectedErrorsAsInternalServerError() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleUnexpected(
                new IllegalStateException("Unrelated failure"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }
}
