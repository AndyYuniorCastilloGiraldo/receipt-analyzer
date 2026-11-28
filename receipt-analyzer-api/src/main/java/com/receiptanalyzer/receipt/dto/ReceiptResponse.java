package com.receiptanalyzer.receipt.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

public record ReceiptResponse(
        Long id,
        String storeName,
        LocalDate purchaseDate,
        BigDecimal total,
        String currency,
        Instant createdAt,
        String merchantTaxId,
        String merchantAddress,
        LocalTime purchaseTime,
        String receiptNumber,
        String receiptType,
        BigDecimal subtotal,
        BigDecimal taxAmount,
        BigDecimal discounts,
        BigDecimal tip,
        String paymentMethod,
        String observations,
        Map<String, String> additionalData) {

    public ReceiptResponse(
            Long id,
            String storeName,
            LocalDate purchaseDate,
            BigDecimal total,
            String currency,
            Instant createdAt) {
        this(id, storeName, purchaseDate, total, currency, createdAt, null, null, null, null, null,
                null, null, null, null, null, null, Map.of());
    }
}
