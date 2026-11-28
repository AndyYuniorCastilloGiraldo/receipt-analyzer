package com.receiptanalyzer.receipt.dto;

import java.math.BigDecimal;
import java.util.Map;

public record CreateReceiptProductRequest(
        String name,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        String unit,
        BigDecimal discount,
        BigDecimal taxAmount,
        String category,
        Map<String, String> additionalData) {

    public CreateReceiptProductRequest(
            String name,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal) {
        this(name, quantity, unitPrice, subtotal, null, null, null, null, null);
    }
}
