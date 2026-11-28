package com.receiptanalyzer.ai.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record AnalyzedReceiptDto(
        @NotBlank @Size(max = 150) String storeName,
        @NotNull @PastOrPresent LocalDate purchaseDate,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal total,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotEmpty @Size(max = 500) List<@NotNull @Valid AnalyzedProductDto> products,
        @Size(max = 32) String merchantTaxId,
        @Size(max = 300) String merchantAddress,
        LocalTime purchaseTime,
        @Size(max = 100) String receiptNumber,
        @Size(max = 80) String receiptType,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal subtotal,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal taxAmount,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal discounts,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal tip,
        @Size(max = 100) String paymentMethod,
        @Size(max = 500) String observations,
        @Size(max = 50) Map<String, String> additionalData) {

    public AnalyzedReceiptDto(
            String storeName,
            LocalDate purchaseDate,
            BigDecimal total,
            String currency,
            List<AnalyzedProductDto> products) {
        this(storeName, purchaseDate, total, currency, products, null, null, null, null, null,
                null, null, null, null, null, null, null);
    }
}
