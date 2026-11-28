package com.receiptanalyzer.receipt.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.receiptanalyzer.product.dto.ProductResponse;
import com.receiptanalyzer.product.entity.Product;
import com.receiptanalyzer.product.mapper.ProductMapper;
import com.receiptanalyzer.product.repository.ProductRepository;
import com.receiptanalyzer.receipt.dto.CreateReceiptRequest;
import com.receiptanalyzer.receipt.dto.CreateReceiptWithProductsRequest;
import com.receiptanalyzer.receipt.dto.ReceiptHistoryResponse;
import com.receiptanalyzer.receipt.dto.ReceiptResponse;
import com.receiptanalyzer.receipt.dto.ReceiptStatisticsResponse;
import com.receiptanalyzer.receipt.dto.ReceiptWithProductsResponse;
import com.receiptanalyzer.receipt.entity.Receipt;
import com.receiptanalyzer.receipt.mapper.ReceiptMapper;
import com.receiptanalyzer.receipt.repository.ReceiptRepository;
import com.receiptanalyzer.shared.exception.BusinessException;
import com.receiptanalyzer.shared.exception.ResourceNotFoundException;
import com.receiptanalyzer.shared.util.EmailNormalizer;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class ReceiptServiceImpl implements ReceiptService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReceiptServiceImpl.class);

    private static final int MAX_HISTORY_PAGE_SIZE = 100;
    private static final int TOP_PRODUCT_LIMIT = 10;

    private final ReceiptRepository receiptRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ReceiptMapper receiptMapper;
    private final ProductMapper productMapper;

    public ReceiptServiceImpl(
            ReceiptRepository receiptRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            ReceiptMapper receiptMapper,
            ProductMapper productMapper) {
        this.receiptRepository = receiptRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.receiptMapper = receiptMapper;
        this.productMapper = productMapper;
    }

    @Override
    @Transactional
    public ReceiptResponse create(String userEmail, CreateReceiptRequest request) {
        User user = findUser(userEmail);
        Receipt receipt = receiptRepository.save(receiptMapper.toEntity(request, user));
        return receiptMapper.toResponse(receipt);
    }

    @Override
    @Transactional
    public ReceiptWithProductsResponse createWithProducts(
            String userEmail,
            CreateReceiptWithProductsRequest request) {
        long startedAt = System.nanoTime();
        long userLookupMillis = 0;
        long receiptSaveMillis = 0;
        long productMappingMillis = 0;
        long productSaveMillis = 0;
        long responseMappingMillis = 0;
        boolean successful = false;
        try {
            long stageStartedAt = System.nanoTime();
            User user;
            try {
                user = findUser(userEmail);
            } finally {
                userLookupMillis = (System.nanoTime() - stageStartedAt) / 1_000_000;
            }

            stageStartedAt = System.nanoTime();
            Receipt receipt;
            try {
                receipt = receiptRepository.save(receiptMapper.toEntity(request, user));
            } finally {
                receiptSaveMillis = (System.nanoTime() - stageStartedAt) / 1_000_000;
            }

            stageStartedAt = System.nanoTime();
            List<Product> products;
            try {
                products = request.products().stream()
                        .map(product -> productMapper.toEntity(product, receipt))
                        .toList();
            } finally {
                productMappingMillis = (System.nanoTime() - stageStartedAt) / 1_000_000;
            }

            stageStartedAt = System.nanoTime();
            List<Product> savedProducts;
            try {
                savedProducts = productRepository.saveAll(products);
            } finally {
                productSaveMillis = (System.nanoTime() - stageStartedAt) / 1_000_000;
            }

            stageStartedAt = System.nanoTime();
            try {
                List<ProductResponse> productResponses = savedProducts.stream()
                        .map(productMapper::toResponse)
                        .collect(Collectors.toUnmodifiableList());
                ReceiptResponse receiptResponse = receiptMapper.toResponse(receipt);
                ReceiptWithProductsResponse response = new ReceiptWithProductsResponse(
                        "Receipt analyzed and saved successfully.",
                        receipt.getId(),
                        receiptResponse,
                        productResponses);
                successful = true;
                return response;
            } finally {
                responseMappingMillis = (System.nanoTime() - stageStartedAt) / 1_000_000;
            }
        } finally {
            LOGGER.info(
                    "receipt.persistence.completed outcome={} persistence_work_ms={} user_lookup_ms={} receipt_save_ms={} product_mapping_ms={} products={} product_save_ms={} response_mapping_ms={}",
                    successful ? "success" : "failure",
                    (System.nanoTime() - startedAt) / 1_000_000,
                    userLookupMillis,
                    receiptSaveMillis,
                    productMappingMillis,
                    request.products().size(),
                    productSaveMillis,
                    responseMappingMillis);
        }
    }

    @Override
    public List<ReceiptResponse> findAllForUser(String userEmail) {
        return receiptRepository.findAllByUser_EmailIgnoreCaseOrderByCreatedAtDesc(
                        EmailNormalizer.normalize(userEmail))
                .stream()
                .map(receiptMapper::toResponse)
                .toList();
    }

    @Override
    public ReceiptHistoryResponse findHistoryForUser(
            String userEmail,
            int page,
            int size,
            boolean ascending,
            String storeName,
            LocalDate fromDate,
            LocalDate toDate) {
        validateDateRange(fromDate, toDate);
        if (page < 0 || size < 1 || size > MAX_HISTORY_PAGE_SIZE) {
            throw new BusinessException("Invalid pagination parameters.", HttpStatus.BAD_REQUEST);
        }

        Sort.Direction direction = ascending ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(direction, "purchaseDate").and(Sort.by(direction, "id")));
        String normalizedStoreName = storeName == null || storeName.isBlank()
                ? null
                : storeName.trim().toLowerCase(Locale.ROOT);
        Page<Receipt> receipts = receiptRepository.findHistoryForUser(
                EmailNormalizer.normalize(userEmail),
                normalizedStoreName,
                fromDate,
                toDate,
                pageRequest);

        return new ReceiptHistoryResponse(
                receipts.getContent().stream().map(receiptMapper::toResponse).toList(),
                receipts.getNumber(),
                receipts.getSize(),
                receipts.getTotalElements(),
                receipts.getTotalPages(),
                receipts.isFirst(),
                receipts.isLast());
    }

    @Override
    public ReceiptStatisticsResponse findStatisticsForUser(
            String userEmail,
            LocalDate fromDate,
            LocalDate toDate) {
        validateDateRange(fromDate, toDate);
        String normalizedEmail = EmailNormalizer.normalize(userEmail);

        List<ReceiptStatisticsResponse.CurrencyExpenseSummary> expensesByCurrency = receiptRepository
                .summarizeExpensesByCurrency(normalizedEmail, fromDate, toDate)
                .stream()
                .map(summary -> new ReceiptStatisticsResponse.CurrencyExpenseSummary(
                        summary.getCurrency(),
                        summary.getTotal(),
                        summary.getReceiptCount()))
                .toList();
        List<ReceiptStatisticsResponse.MonthlyExpenseSummary> expensesByMonth = receiptRepository
                .summarizeExpensesByMonth(normalizedEmail, fromDate, toDate)
                .stream()
                .map(summary -> new ReceiptStatisticsResponse.MonthlyExpenseSummary(
                        YearMonth.of(summary.getPurchaseYear(), summary.getPurchaseMonth()),
                        summary.getCurrency(),
                        summary.getTotal(),
                        summary.getReceiptCount()))
                .toList();
        List<ReceiptStatisticsResponse.StoreExpenseSummary> expensesByStore = receiptRepository
                .summarizeExpensesByStore(normalizedEmail, fromDate, toDate)
                .stream()
                .map(summary -> new ReceiptStatisticsResponse.StoreExpenseSummary(
                        summary.getStoreName(),
                        summary.getCurrency(),
                        summary.getTotal(),
                        summary.getReceiptCount()))
                .toList();
        List<ReceiptStatisticsResponse.TopProductSummary> mostPurchasedProducts = receiptRepository
                .summarizeMostPurchasedProducts(
                        normalizedEmail,
                        fromDate,
                        toDate,
                        PageRequest.of(0, TOP_PRODUCT_LIMIT))
                .stream()
                .map(summary -> new ReceiptStatisticsResponse.TopProductSummary(
                        summary.getName(),
                        summary.getTotalQuantity(),
                        summary.getReceiptCount()))
                .toList();
        List<ReceiptStatisticsResponse.ExpenseComponentsSummary> expenseComponentsByCurrency = receiptRepository
                .summarizeExpenseComponentsByCurrency(normalizedEmail, fromDate, toDate)
                .stream()
                .filter(summary -> summary.getSubtotal() != null
                        || summary.getTaxAmount() != null
                        || summary.getDiscounts() != null
                        || summary.getTip() != null)
                .map(summary -> new ReceiptStatisticsResponse.ExpenseComponentsSummary(
                        summary.getCurrency(),
                        summary.getSubtotal(),
                        summary.getTaxAmount(),
                        summary.getDiscounts(),
                        summary.getTip()))
                .toList();
        List<ReceiptStatisticsResponse.ProductCategorySummary> productsByCategory = receiptRepository
                .summarizeProductsByCategory(
                        normalizedEmail,
                        fromDate,
                        toDate,
                        PageRequest.of(0, TOP_PRODUCT_LIMIT))
                .stream()
                .map(summary -> new ReceiptStatisticsResponse.ProductCategorySummary(
                        summary.getCategory(),
                        summary.getTotalQuantity(),
                        summary.getProductCount()))
                .toList();

        return new ReceiptStatisticsResponse(
                expensesByCurrency,
                expensesByMonth,
                expensesByStore,
                mostPurchasedProducts,
                expenseComponentsByCurrency,
                productsByCategory);
    }

    @Override
    public ReceiptResponse findByIdForUser(Long id, String userEmail) {
        Receipt receipt = receiptRepository.findByIdAndUser_EmailIgnoreCase(
                        id, EmailNormalizer.normalize(userEmail))
                .orElseThrow(() -> new ResourceNotFoundException("Receipt was not found."));
        return receiptMapper.toResponse(receipt);
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(EmailNormalizer.normalize(email))
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found."));
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BusinessException(
                    "fromDate must be on or before toDate.",
                    HttpStatus.BAD_REQUEST);
        }
    }
}
