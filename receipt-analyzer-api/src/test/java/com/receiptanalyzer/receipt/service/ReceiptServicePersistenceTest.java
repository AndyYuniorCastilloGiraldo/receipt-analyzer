package com.receiptanalyzer.receipt.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import com.receiptanalyzer.product.repository.ProductRepository;
import com.receiptanalyzer.receipt.dto.CreateReceiptProductRequest;
import com.receiptanalyzer.receipt.dto.CreateReceiptWithProductsRequest;
import com.receiptanalyzer.receipt.repository.ReceiptRepository;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.repository.UserRepository;

@SpringBootTest
class ReceiptServicePersistenceTest {

    @Autowired
    private ReceiptService receiptService;

    @Autowired
    private ReceiptRepository receiptRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void persistsReceiptAndProductsForAuthenticatedEmailOnly() {
        String ownerEmail = uniqueEmail("owner");
        String otherEmail = uniqueEmail("other");
        createUser(ownerEmail);
        createUser(otherEmail);

        var result = receiptService.createWithProducts(ownerEmail, validRequest());

        assertEquals(1, result.products().size());
        assertTrue(receiptRepository.findByIdAndUser_EmailIgnoreCase(result.receiptId(), ownerEmail).isPresent());
        assertFalse(receiptRepository.findByIdAndUser_EmailIgnoreCase(result.receiptId(), otherEmail).isPresent());
        assertEquals(
                1,
                productRepository.findAllByReceipt_IdAndReceipt_User_EmailIgnoreCaseOrderById(
                        result.receiptId(),
                        ownerEmail).size());
        assertTrue(productRepository.findAllByReceipt_IdAndReceipt_User_EmailIgnoreCaseOrderById(
                        result.receiptId(),
                        otherEmail)
                .isEmpty());
    }

    @Test
    void rollsBackReceiptWhenProductPersistenceFails() {
        String ownerEmail = uniqueEmail("rollback");
        createUser(ownerEmail);
        long receiptCountBefore = receiptRepository.count();
        long productCountBefore = productRepository.count();
        var invalidProductRequest = new CreateReceiptWithProductsRequest(
                "Rollback Shop",
                LocalDate.now(),
                new BigDecimal("5.00"),
                "USD",
                List.of(new CreateReceiptProductRequest(
                        "Item",
                        BigDecimal.ONE,
                        null,
                        new BigDecimal("5.00"))));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> receiptService.createWithProducts(ownerEmail, invalidProductRequest));

        assertEquals(receiptCountBefore, receiptRepository.count());
        assertEquals(productCountBefore, productRepository.count());
    }

    private CreateReceiptWithProductsRequest validRequest() {
        return new CreateReceiptWithProductsRequest(
                "Market",
                LocalDate.of(2026, 1, 15),
                new BigDecimal("12.50"),
                "USD",
                List.of(new CreateReceiptProductRequest(
                        "Milk",
                        new BigDecimal("2"),
                        new BigDecimal("6.25"),
                        new BigDecimal("12.50"))));
    }

    private User createUser(String email) {
        User user = new User();
        user.setFullName("Receipt Test User");
        user.setEmail(email);
        user.setPasswordHash("not-used-by-this-test");
        return userRepository.saveAndFlush(user);
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.test";
    }
}
