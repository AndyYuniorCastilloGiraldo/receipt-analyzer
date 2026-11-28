package com.receiptanalyzer.receipt.dto;

import java.util.List;

import com.receiptanalyzer.product.dto.ProductResponse;

public record ReceiptWithProductsResponse(
        String message,
        Long receiptId,
        ReceiptResponse receipt,
        List<ProductResponse> products) {
}
