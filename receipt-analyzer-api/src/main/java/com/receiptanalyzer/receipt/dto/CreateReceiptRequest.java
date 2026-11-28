package com.receiptanalyzer.receipt.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateReceiptRequest(
        @NotBlank @Size(max = 150) String storeName,
        @PastOrPresent LocalDate purchaseDate,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal total,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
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

    public CreateReceiptRequest(
            String storeName,
            LocalDate purchaseDate,
            BigDecimal total,
            String currency) {
        this(storeName, purchaseDate, total, currency, null, null, null, null, null, null, null,
                null, null, null, null, null);
    }
}
