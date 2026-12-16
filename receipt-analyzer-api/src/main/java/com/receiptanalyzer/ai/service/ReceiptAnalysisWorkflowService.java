package com.receiptanalyzer.ai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.receiptanalyzer.ai.mapper.ReceiptAnalysisMapper;
import com.receiptanalyzer.receipt.dto.ReceiptWithProductsResponse;
import com.receiptanalyzer.receipt.service.ReceiptService;

import org.springframework.web.multipart.MultipartFile;

@Service
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class ReceiptAnalysisWorkflowService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReceiptAnalysisWorkflowService.class);

    private final ReceiptAnalysisService analysisService;
    private final ReceiptAnalysisMapper analysisMapper;
    private final ReceiptService receiptService;

    public ReceiptAnalysisWorkflowService(
            ReceiptAnalysisService analysisService,
            ReceiptAnalysisMapper analysisMapper,
            ReceiptService receiptService) {
        this.analysisService = analysisService;
        this.analysisMapper = analysisMapper;
        this.receiptService = receiptService;
    }

    public ReceiptWithProductsResponse analyzeAndSave(String authenticatedEmail, MultipartFile image) {
        long startedAt = System.nanoTime();
        boolean successful = false;
        try {
            var analyzedReceipt = analysisService.analyzeStructured(image, authenticatedEmail);

            long mappingStartedAt = System.nanoTime();
            var createRequest = analysisMapper.toCreateRequest(analyzedReceipt);
            LOGGER.info(
                    "receipt.analysis.request_mapping.completed elapsed_ms={}",
                    (System.nanoTime() - mappingStartedAt) / 1_000_000);

            ReceiptWithProductsResponse response = receiptService.createWithProducts(
                    authenticatedEmail,
                    createRequest);
            successful = true;
            return response;
        } finally {
            LOGGER.info(
                    "receipt.analysis.workflow.completed outcome={} workflow_total_ms={}",
                    successful ? "success" : "failure",
                    (System.nanoTime() - startedAt) / 1_000_000);
        }
    }
}
