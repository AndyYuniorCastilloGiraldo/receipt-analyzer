package com.receiptanalyzer.ai.mapper;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Validator;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import com.receiptanalyzer.ai.dto.AnalyzedReceiptDto;
import com.receiptanalyzer.ai.dto.ReceiptAnalysisResult;
import com.receiptanalyzer.receipt.dto.CreateReceiptProductRequest;
import com.receiptanalyzer.receipt.dto.CreateReceiptWithProductsRequest;
import com.receiptanalyzer.shared.exception.BusinessException;

@Component
public class ReceiptAnalysisMapper {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReceiptAnalysisMapper.class);

    private final ObjectMapper objectMapper;
    private final Validator validator;

    public ReceiptAnalysisMapper(ObjectMapper objectMapper, Validator validator) {
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    public ReceiptAnalysisResult toResult(String modelOutput) {
        return new ReceiptAnalysisResult(modelOutput);
    }

    public AnalyzedReceiptDto toStructuredResult(String modelOutput) {
        long startedAt = System.nanoTime();
        long jsonConversionMillis = 0;
        long validationMillis = 0;
        boolean successful = false;
        try {
            if (modelOutput == null || modelOutput.isBlank()) {
                throw new BusinessException(
                        "Gemini returned an empty receipt response.",
                        HttpStatus.BAD_GATEWAY);
            }

            AnalyzedReceiptDto result;
            long conversionStartedAt = System.nanoTime();
            try {
                result = objectMapper.readValue(stripMarkdownFence(modelOutput), AnalyzedReceiptDto.class);
            } catch (JacksonException exception) {
                throw new BusinessException(
                        "Gemini returned invalid receipt JSON.",
                        HttpStatus.BAD_GATEWAY);
            } finally {
                jsonConversionMillis = (System.nanoTime() - conversionStartedAt) / 1_000_000;
            }
            if (result == null) {
                throw new BusinessException(
                        "Gemini returned an empty receipt response.",
                        HttpStatus.BAD_GATEWAY);
            }

            BeanPropertyBindingResult validationResult = new BeanPropertyBindingResult(result, "receiptAnalysis");
            long validationStartedAt = System.nanoTime();
            try {
                validator.validate(result, validationResult);
            } finally {
                validationMillis = (System.nanoTime() - validationStartedAt) / 1_000_000;
            }
            if (validationResult.hasErrors()) {
                String validationMessage = validationResult.getFieldErrors().stream()
                        .map(error -> error.getField() + ": " + error.getDefaultMessage())
                        .collect(Collectors.joining("; "));
                throw new BusinessException(
                        "Gemini response is incomplete or invalid: " + validationMessage,
                        HttpStatus.BAD_GATEWAY);
            }
            successful = true;
            return result;
        } finally {
            LOGGER.info(
                    "receipt.analysis.json_validation.completed outcome={} total_ms={} conversion_ms={} validation_ms={}",
                    successful ? "success" : "failure",
                    (System.nanoTime() - startedAt) / 1_000_000,
                    jsonConversionMillis,
                    validationMillis);
        }
    }

    public CreateReceiptWithProductsRequest toCreateRequest(AnalyzedReceiptDto analysis) {
        return new CreateReceiptWithProductsRequest(
                analysis.storeName(),
                analysis.purchaseDate(),
                analysis.total(),
                analysis.currency(),
                analysis.products().stream()
                        .map(product -> new CreateReceiptProductRequest(
                                product.name(),
                                product.quantity(),
                                product.unitPrice(),
                                product.subtotal(),
                                product.unit(),
                                product.discount(),
                                product.taxAmount(),
                                product.category(),
                                product.additionalData()))
                        .toList(),
                analysis.merchantTaxId(),
                analysis.merchantAddress(),
                analysis.purchaseTime(),
                analysis.receiptNumber(),
                analysis.receiptType(),
                analysis.subtotal(),
                analysis.taxAmount(),
                analysis.discounts(),
                analysis.tip(),
                analysis.paymentMethod(),
                analysis.observations(),
                analysis.additionalData());
    }

    private String stripMarkdownFence(String modelOutput) {
        String content = modelOutput.trim();
        if (!content.startsWith("```")) {
            return content;
        }
        int firstLineEnd = content.indexOf('\n');
        int closingFence = content.lastIndexOf("```");
        if (firstLineEnd < 0 || closingFence <= firstLineEnd) {
            return content;
        }
        return content.substring(firstLineEnd + 1, closingFence).trim();
    }
}
