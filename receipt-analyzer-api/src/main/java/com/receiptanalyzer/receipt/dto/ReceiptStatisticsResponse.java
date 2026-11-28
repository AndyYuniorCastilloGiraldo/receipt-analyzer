package com.receiptanalyzer.receipt.dto;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record ReceiptStatisticsResponse(
        List<CurrencyExpenseSummary> expensesByCurrency,
        List<MonthlyExpenseSummary> expensesByMonth,
        List<StoreExpenseSummary> expensesByStore,
        List<TopProductSummary> mostPurchasedProducts,
        List<ExpenseComponentsSummary> expensesComponentsByCurrency,
        List<ProductCategorySummary> productsByCategory) {

    public ReceiptStatisticsResponse(
            List<CurrencyExpenseSummary> expensesByCurrency,
            List<MonthlyExpenseSummary> expensesByMonth,
            List<StoreExpenseSummary> expensesByStore,
            List<TopProductSummary> mostPurchasedProducts) {
        this(expensesByCurrency, expensesByMonth, expensesByStore, mostPurchasedProducts,
                    List.of(), List.of());
    }

    public record ExpenseComponentsSummary(
            String currency,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal discounts,
            BigDecimal tip) {
    }

    public record ProductCategorySummary(
            String category,
            BigDecimal totalQuantity,
            Long productCount) {
    }

    public record CurrencyExpenseSummary(
            String currency,
            BigDecimal total,
            Long receiptCount) {
    }

    public record MonthlyExpenseSummary(
            YearMonth month,
            String currency,
            BigDecimal total,
            Long receiptCount) {
    }

    public record StoreExpenseSummary(
            String storeName,
            String currency,
            BigDecimal total,
            Long receiptCount) {
    }

    public record TopProductSummary(
            String name,
            BigDecimal totalQuantity,
            Long receiptCount) {
    }
}
