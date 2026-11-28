package com.receiptanalyzer.receipt.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import com.receiptanalyzer.product.mapper.ProductMapper;
import com.receiptanalyzer.product.repository.ProductRepository;
import com.receiptanalyzer.receipt.dto.ReceiptResponse;
import com.receiptanalyzer.receipt.entity.Receipt;
import com.receiptanalyzer.receipt.mapper.ReceiptAdditionalDataMapper;
import com.receiptanalyzer.receipt.mapper.ReceiptMapper;
import com.receiptanalyzer.receipt.repository.ReceiptRepository;
import com.receiptanalyzer.shared.exception.BusinessException;
import com.receiptanalyzer.user.repository.UserRepository;
import tools.jackson.databind.ObjectMapper;

class ReceiptServiceImplTest {

    private ReceiptRepository receiptRepository;
    private ReceiptServiceImpl receiptService;

    @BeforeEach
    void setUp() {
        receiptRepository = mock(ReceiptRepository.class);
        receiptService = new ReceiptServiceImpl(
                receiptRepository,
                mock(ProductRepository.class),
                mock(UserRepository.class),
                new ReceiptMapper(new ReceiptAdditionalDataMapper(new ObjectMapper())),
                mock(ProductMapper.class));
    }

    @Test
    void paginatedHistoryNormalizesOwnerAndMapsReceiptDto() {
        Receipt receipt = new Receipt();
        receipt.setStoreName("Market");
        receipt.setPurchaseDate(LocalDate.of(2026, 1, 15));
        receipt.setTotal(new BigDecimal("12.50"));
        receipt.setCurrency("USD");
        when(receiptRepository.findHistoryForUser(
                eq("owner@example.com"),
                eq("market"),
                eq(LocalDate.of(2026, 1, 1)),
                eq(LocalDate.of(2026, 1, 31)),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(receipt), PageRequest.of(0, 5), 1));

        var result = receiptService.findHistoryForUser(
                " Owner@Example.com ",
                0,
                5,
                false,
                " Market ",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 31));

        assertEquals(1, result.totalElements());
        assertEquals(1, result.content().size());
        assertEquals("Market", result.content().getFirst().storeName());
        verify(receiptRepository).findHistoryForUser(
                eq("owner@example.com"),
                eq("market"),
                eq(LocalDate.of(2026, 1, 1)),
                eq(LocalDate.of(2026, 1, 31)),
                any(Pageable.class));
    }

    @Test
    void rejectsInvalidDateRangeBeforeQueryingRepository() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> receiptService.findStatisticsForUser(
                        "owner@example.com",
                        LocalDate.of(2026, 2, 1),
                        LocalDate.of(2026, 1, 1)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(receiptRepository, never()).summarizeExpensesByCurrency(any(), any(), any());
    }
}
