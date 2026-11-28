package com.receiptanalyzer.receipt.dto;

import java.util.List;

public record ReceiptHistoryResponse(
        List<ReceiptResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {
}
