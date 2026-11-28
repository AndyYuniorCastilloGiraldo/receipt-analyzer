package com.receiptanalyzer.receipt.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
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

    @Test
    void persistsOptionalCommercialFieldsAndFiltersSensitiveData() {
        String ownerEmail = uniqueEmail("metadata");
        createUser(ownerEmail);
        var request = new CreateReceiptWithProductsRequest(
                "Market",
                LocalDate.of(2026, 1, 15),
                new BigDecimal("12.50"),
                "PEN",
                List.of(new CreateReceiptProductRequest(
                        "Manzana",
                        new BigDecimal("2"),
                        new BigDecimal("5.30"),
                        new BigDecimal("10.60"),
                        "kg",
                        new BigDecimal("0.01"),
                        new BigDecimal("1.91"),
                        "Frutas",
                        Map.of(
                                "brand", "Local",
                                "customerName", "Nombre innecesario",
                                "cardNumber", "4111111111111111"))),
                "20123456789",
                "Av. Comercio 123",
                LocalTime.of(14, 32, 10),
                "F001-123",
                "Factura",
                new BigDecimal("10.59"),
                new BigDecimal("1.91"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "Visa 4111111111111111",
                "Customer email buyer@example.test",
                Map.of(
                        "terminal", "Caja 04",
                        "customerEmail", "buyer@example.test",
                        "accountNumber", "1234567890123456"));

        var result = receiptService.createWithProducts(ownerEmail, request);

        assertEquals("20123456789", result.receipt().merchantTaxId());
        assertEquals("Av. Comercio 123", result.receipt().merchantAddress());
        assertEquals(LocalTime.of(14, 32, 10), result.receipt().purchaseTime());
        assertEquals(new BigDecimal("1.91"), result.receipt().taxAmount());
        assertEquals("Caja 04", result.receipt().additionalData().get("terminal"));
        assertEquals(1, result.receipt().additionalData().size());
        assertEquals(null, result.receipt().paymentMethod());
        assertEquals(null, result.receipt().observations());
        assertEquals("kg", result.products().getFirst().unit());
        assertEquals("Frutas", result.products().getFirst().category());
        assertEquals("Local", result.products().getFirst().additionalData().get("brand"));
        assertEquals(1, result.products().getFirst().additionalData().size());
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
