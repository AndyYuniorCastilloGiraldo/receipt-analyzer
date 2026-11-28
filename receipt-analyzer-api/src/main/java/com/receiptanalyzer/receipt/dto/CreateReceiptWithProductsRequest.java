package com.receiptanalyzer.receipt.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.List;

public record CreateReceiptWithProductsRequest(
        String storeName,
        LocalDate purchaseDate,
        BigDecimal total,
        String currency,
        List<CreateReceiptProductRequest> products,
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

    public CreateReceiptWithProductsRequest(
            String storeName,
            LocalDate purchaseDate,
            BigDecimal total,
            String currency,
            List<CreateReceiptProductRequest> products) {
        this(storeName, purchaseDate, total, currency, products, null, null, null, null, null,
                null, null, null, null, null, null, null);
    }
}
