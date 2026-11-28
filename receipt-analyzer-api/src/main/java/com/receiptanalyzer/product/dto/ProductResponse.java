package com.receiptanalyzer.product.dto;

import java.math.BigDecimal;
import java.util.Map;

public record ProductResponse(
        Long id,
        String name,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        String unit,
        BigDecimal discount,
        BigDecimal taxAmount,
        String category,
        Map<String, String> additionalData) {

    public ProductResponse(
            Long id,
            String name,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal) {
        this(id, name, quantity, unitPrice, subtotal, null, null, null, null, Map.of());
    }
}
