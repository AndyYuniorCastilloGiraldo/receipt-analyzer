package com.receiptanalyzer.receipt.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.receiptanalyzer.receipt.dto.CreateReceiptRequest;
import com.receiptanalyzer.receipt.dto.ReceiptHistoryResponse;
import com.receiptanalyzer.receipt.dto.ReceiptResponse;
import com.receiptanalyzer.receipt.dto.ReceiptStatisticsResponse;
import com.receiptanalyzer.receipt.service.ReceiptService;
import com.receiptanalyzer.shared.constants.ApiRoutes;
import com.receiptanalyzer.shared.response.ApiResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@RestController
@RequestMapping(ApiRoutes.RECEIPTS)
@SecurityRequirement(name = "bearerAuth")
@Validated
public class ReceiptController {

    private final ReceiptService receiptService;

    public ReceiptController(ReceiptService receiptService) {
        this.receiptService = receiptService;
    }

    @PostMapping
    @Operation(summary = "Create a receipt for the authenticated user")
    public ApiResponse<ReceiptResponse> create(
            Authentication authentication,
            @Valid @RequestBody CreateReceiptRequest request) {
        ReceiptResponse receipt = receiptService.create(authentication.getName(), request);
        return ApiResponse.success(HttpStatus.CREATED, "Receipt created", receipt);
    }

    @GetMapping
    @Operation(summary = "List receipts belonging to the authenticated user")
    public ApiResponse<List<ReceiptResponse>> findAll(Authentication authentication) {
        List<ReceiptResponse> receipts = receiptService.findAllForUser(authentication.getName());
        return ApiResponse.success(HttpStatus.OK, "Receipts retrieved", receipts);
    }

    @GetMapping("/history")
    @Operation(
            summary = "Get paginated receipt history for the authenticated user",
            description = "Filter by store-name substring and purchase-date range. "
                    + "Results include the receipt's optional commercial/tax metadata and are ordered "
                    + "by purchase date, then receipt ID. Older receipts return null or empty optional fields.")
    public ApiResponse<ReceiptHistoryResponse> findHistory(
            Authentication authentication,
            @Parameter(description = "Zero-based page index", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size, from 1 to 100", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @Parameter(description = "Sort by purchase date, ascending or descending")
            @RequestParam(defaultValue = "DESC") Sort.Direction direction,
            @Parameter(description = "Optional store-name substring", example = "Market")
            @RequestParam(required = false) @Size(max = 150) String storeName,
            @Parameter(description = "Inclusive start date (ISO-8601)", example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate fromDate,
            @Parameter(description = "Inclusive end date (ISO-8601)", example = "2026-01-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate toDate) {
        ReceiptHistoryResponse history = receiptService.findHistoryForUser(
                authentication.getName(),
                page,
                size,
                direction.isAscending(),
                storeName,
                fromDate,
                toDate);
        return ApiResponse.success(HttpStatus.OK, "Receipt history retrieved", history);
    }

    @GetMapping("/statistics")
    @Operation(
            summary = "Get spending statistics for the authenticated user",
            description = "Returns expense totals by currency, monthly and store breakdowns, "
                    + "the ten most purchased products, optional tax/discount/tip totals and product "
                    + "category summaries when available. Optional date bounds are inclusive.")
    public ApiResponse<ReceiptStatisticsResponse> findStatistics(
            Authentication authentication,
            @Parameter(description = "Inclusive start date (ISO-8601)", example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate fromDate,
            @Parameter(description = "Inclusive end date (ISO-8601)", example = "2026-01-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate toDate) {
        ReceiptStatisticsResponse statistics = receiptService.findStatisticsForUser(
                authentication.getName(),
                fromDate,
                toDate);
        return ApiResponse.success(HttpStatus.OK, "Receipt statistics retrieved", statistics);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get one receipt belonging to the authenticated user",
            description = "Returns the receipt and optional merchant, payment, tax and commercial metadata. "
                    + "Fields absent from older receipts are null or empty.")
    public ApiResponse<ReceiptResponse> findById(
            Authentication authentication,
            @PathVariable @Positive Long id) {
        ReceiptResponse receipt = receiptService.findByIdForUser(id, authentication.getName());
        return ApiResponse.success(HttpStatus.OK, "Receipt retrieved", receipt);
    }
}
