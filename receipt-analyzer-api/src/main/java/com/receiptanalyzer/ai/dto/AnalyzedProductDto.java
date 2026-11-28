package com.receiptanalyzer.ai.dto;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record AnalyzedProductDto(
        @NotBlank @Size(max = 180) String name,
        @NotNull @Positive @Digits(integer = 7, fraction = 3) BigDecimal quantity,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal unitPrice,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal subtotal,
        @Size(max = 40) String unit,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal discount,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal taxAmount,
        @Size(max = 100) String category,
        @Size(max = 50) Map<String, String> additionalData) {

    public AnalyzedProductDto(
            String name,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal) {
        this(name, quantity, unitPrice, subtotal, null, null, null, null, null);
    }
}
