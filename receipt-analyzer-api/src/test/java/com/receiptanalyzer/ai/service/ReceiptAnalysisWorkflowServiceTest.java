package com.receiptanalyzer.ai.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.receiptanalyzer.ai.dto.AnalyzedProductDto;
import com.receiptanalyzer.ai.dto.AnalyzedReceiptDto;
import com.receiptanalyzer.ai.mapper.ReceiptAnalysisMapper;
import com.receiptanalyzer.receipt.dto.CreateReceiptProductRequest;
import com.receiptanalyzer.receipt.dto.CreateReceiptWithProductsRequest;
import com.receiptanalyzer.receipt.dto.ReceiptWithProductsResponse;
import com.receiptanalyzer.receipt.service.ReceiptService;
import com.receiptanalyzer.shared.exception.BusinessException;

import static org.mockito.Mockito.mock;

class ReceiptAnalysisWorkflowServiceTest {

    private ReceiptAnalysisService analysisService;
    private ReceiptAnalysisMapper analysisMapper;
    private ReceiptService receiptService;
    private ReceiptAnalysisWorkflowService workflowService;

    @BeforeEach
    void setUp() {
        analysisService = mock(ReceiptAnalysisService.class);
        analysisMapper = mock(ReceiptAnalysisMapper.class);
        receiptService = mock(ReceiptService.class);
        workflowService = new ReceiptAnalysisWorkflowService(
                analysisService,
                analysisMapper,
                receiptService);
    }

    @Test
    void sendsAuthenticatedEmailThroughAnalysisAndPersistenceFlow() {
        var image = new MockMultipartFile("image", "receipt.png", "image/png", new byte[] {1});
        var analyzed = new AnalyzedReceiptDto(
                "Market",
                LocalDate.of(2026, 1, 15),
                new BigDecimal("12.50"),
                "USD",
                List.of(new AnalyzedProductDto(
                        "Milk",
                        new BigDecimal("2"),
                        new BigDecimal("6.25"),
                        new BigDecimal("12.50"))));
        var createRequest = new CreateReceiptWithProductsRequest(
                "Market",
                analyzed.purchaseDate(),
                analyzed.total(),
                analyzed.currency(),
                List.of(new CreateReceiptProductRequest(
                        "Milk",
                        new BigDecimal("2"),
                        new BigDecimal("6.25"),
                        new BigDecimal("12.50"))));
        var savedResponse = new ReceiptWithProductsResponse("saved", 13L, null, List.of());

        when(analysisService.analyzeStructured(image, "owner@example.com")).thenReturn(analyzed);
        when(analysisMapper.toCreateRequest(analyzed)).thenReturn(createRequest);
        when(receiptService.createWithProducts("owner@example.com", createRequest)).thenReturn(savedResponse);

        var result = workflowService.analyzeAndSave("owner@example.com", image);

        assertSame(savedResponse, result);
        verify(receiptService).createWithProducts("owner@example.com", createRequest);
    }

    @Test
    void invalidGeminiResponseDoesNotSaveReceipt() {
        var image = new MockMultipartFile("image", "receipt.png", "image/png", new byte[] {1});
        when(analysisService.analyzeStructured(image, "owner@example.com"))
                .thenThrow(new BusinessException("Invalid Gemini response."));

        assertThrows(
                BusinessException.class,
                () -> workflowService.analyzeAndSave("owner@example.com", image));

        verify(receiptService, never()).createWithProducts(any(), any());
    }
}
