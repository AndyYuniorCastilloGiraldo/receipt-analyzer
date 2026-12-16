package com.receiptanalyzer.ai.controller;

import java.util.Map;

import com.google.genai.errors.ServerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MultipartFile;

import com.receiptanalyzer.ai.dto.ReceiptAnalysisRequest;
import com.receiptanalyzer.ai.dto.ReceiptAnalysisResult;
import com.receiptanalyzer.ai.service.ReceiptAnalysisService;
import com.receiptanalyzer.ai.service.ReceiptAnalysisWorkflowService;
import com.receiptanalyzer.receipt.dto.ReceiptWithProductsResponse;
import com.receiptanalyzer.shared.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/ai/receipt-analysis")
@SecurityRequirement(name = "bearerAuth")
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class ReceiptAnalysisController {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReceiptAnalysisController.class);

    private final ReceiptAnalysisService receiptAnalysisService;
    private final ReceiptAnalysisWorkflowService workflowService;

    public ReceiptAnalysisController(
            ReceiptAnalysisService receiptAnalysisService,
            ReceiptAnalysisWorkflowService workflowService) {
        this.receiptAnalysisService = receiptAnalysisService;
        this.workflowService = workflowService;
    }

    @PostMapping
    @Operation(summary = "Analyze a receipt image with Gemini")
    public ApiResponse<ReceiptAnalysisResult> analyze(
            Authentication authentication,
            @Valid @RequestBody ReceiptAnalysisRequest request) {
        ReceiptAnalysisResult result = receiptAnalysisService.analyze(request, authentication.getName());
        return ApiResponse.success(HttpStatus.OK, "Receipt image analyzed", result);
    }

    @ExceptionHandler(ServerException.class)
    public ResponseEntity<ApiResponse<Void>> handleGeminiServerException(ServerException exception) {
        LOGGER.warn("Gemini returned HTTP {}; mapping to service unavailable", exception.code());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.error(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "El servicio de análisis de recibos está temporalmente saturado, intenta de nuevo en unos momentos",
                        Map.of()));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Analyze and save a receipt image with Gemini",
            description = "Extracts visible merchant, receipt totals, product details and safe commercial "
                    + "metadata. Card/security credentials and unnecessary customer personal data are excluded.")
    public ApiResponse<ReceiptWithProductsResponse> analyzeAndSave(
            Authentication authentication,
            @Parameter(description = "JPEG, PNG, or WebP receipt image (maximum 10 MB)")
            @RequestPart("image") MultipartFile image) {
        long startedAt = System.nanoTime();
        boolean successful = false;
        long imageSize = image == null ? 0 : image.getSize();
        LOGGER.info("receipt.analysis.upload.received image_bytes={}", imageSize);
        try {
            ReceiptWithProductsResponse result = workflowService.analyzeAndSave(
                    authentication.getName(),
                    image);
            successful = true;
            return ApiResponse.success(HttpStatus.CREATED, result.message(), result);
        } finally {
            LOGGER.info(
                    "receipt.analysis.upload.completed outcome={} endpoint_total_ms={} image_bytes={}",
                    successful ? "success" : "failure",
                    (System.nanoTime() - startedAt) / 1_000_000,
                    imageSize);
        }
    }
}
