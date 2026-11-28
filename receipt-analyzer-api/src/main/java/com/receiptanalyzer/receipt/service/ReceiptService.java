package com.receiptanalyzer.receipt.service;

import java.time.LocalDate;
import java.util.List;

import com.receiptanalyzer.receipt.dto.CreateReceiptRequest;
import com.receiptanalyzer.receipt.dto.CreateReceiptWithProductsRequest;
import com.receiptanalyzer.receipt.dto.ReceiptHistoryResponse;
import com.receiptanalyzer.receipt.dto.ReceiptResponse;
import com.receiptanalyzer.receipt.dto.ReceiptStatisticsResponse;
import com.receiptanalyzer.receipt.dto.ReceiptWithProductsResponse;

public interface ReceiptService {

    ReceiptResponse create(String userEmail, CreateReceiptRequest request);

    ReceiptWithProductsResponse createWithProducts(
            String userEmail,
            CreateReceiptWithProductsRequest request);

    List<ReceiptResponse> findAllForUser(String userEmail);

    ReceiptHistoryResponse findHistoryForUser(
            String userEmail,
            int page,
            int size,
            boolean ascending,
            String storeName,
            LocalDate fromDate,
            LocalDate toDate);

    ReceiptStatisticsResponse findStatisticsForUser(
            String userEmail,
            LocalDate fromDate,
            LocalDate toDate);

    ReceiptResponse findByIdForUser(Long id, String userEmail);
}
