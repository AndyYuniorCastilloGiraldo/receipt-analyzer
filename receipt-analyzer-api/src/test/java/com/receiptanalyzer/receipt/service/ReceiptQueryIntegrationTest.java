package com.receiptanalyzer.receipt.service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.web.servlet.MockMvc;

import com.receiptanalyzer.receipt.dto.CreateReceiptProductRequest;
import com.receiptanalyzer.receipt.dto.CreateReceiptWithProductsRequest;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class ReceiptQueryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReceiptService receiptService;

    @Test
    void historyAndStatisticsArePaginatedFilteredAndIsolatedByAuthenticatedUser() throws Exception {
        String ownerEmail = createUser("owner");
        String otherEmail = createUser("other");
        var detailedReceipt = receiptService.createWithProducts(
                ownerEmail,
                new CreateReceiptWithProductsRequest(
                        "Market One",
                        LocalDate.of(2026, 1, 15),
                        new BigDecimal("15.00"),
                        "USD",
                        List.of(new CreateReceiptProductRequest(
                                "Coffee",
                                new BigDecimal("2"),
                                new BigDecimal("5.00"),
                                new BigDecimal("10.00"),
                                "bag",
                                null,
                                new BigDecimal("1.00"),
                                "Beverages",
                                null)),
                        "20123456789",
                        "Av. Comercio",
                        null,
                        "F001-1",
                        "Factura",
                        new BigDecimal("14.00"),
                        new BigDecimal("1.00"),
                        null,
                        null,
                        "Efectivo",
                        null,
                        null));
        saveReceipt(ownerEmail, "Market Two", LocalDate.of(2026, 2, 2), "8.00", "USD",
                product("Coffee", "1", "8.00", "8.00"));
        saveReceipt(ownerEmail, "Other Store", LocalDate.of(2026, 1, 20), "30.00", "PEN",
                product("Rice", "3", "10.00", "30.00"));
        Long otherReceiptId = saveReceipt(otherEmail, "Market One", LocalDate.of(2026, 1, 15), "999.00", "USD",
                product("Coffee", "99", "10.00", "990.00"));
        String token = tokenFor(ownerEmail);

        mockMvc.perform(get("/v1/receipts/{id}", detailedReceipt.receiptId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.merchantTaxId").value("20123456789"))
                .andExpect(jsonPath("$.data.merchantAddress").value("Av. Comercio"))
                .andExpect(jsonPath("$.data.receiptNumber").value("F001-1"))
                .andExpect(jsonPath("$.data.taxAmount").value(1.0));

        mockMvc.perform(get("/v1/receipts/{id}", otherReceiptId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/v1/receipts/{id}/products", otherReceiptId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/v1/receipts/{id}/products", detailedReceipt.receiptId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].unit").value("bag"))
                .andExpect(jsonPath("$.data[0].category").value("Beverages"))
                .andExpect(jsonPath("$.data[0].taxAmount").value(1.0));

        mockMvc.perform(get("/v1/receipts/history")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "0")
                        .param("size", "1")
                        .param("direction", "ASC")
                        .param("storeName", "Market")
                        .param("fromDate", "2026-01-01")
                        .param("toDate", "2026-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].storeName").value("Market One"))
                .andExpect(jsonPath("$.data.content[0].merchantTaxId").value("20123456789"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(1));

        mockMvc.perform(get("/v1/receipts/statistics")
                        .header("Authorization", "Bearer " + token)
                        .param("fromDate", "2026-01-01")
                        .param("toDate", "2026-02-28"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expensesByCurrency.length()").value(2))
                .andExpect(jsonPath("$.data.expensesByCurrency[0].currency").value("PEN"))
                .andExpect(jsonPath("$.data.expensesByCurrency[0].total").value(30.0))
                .andExpect(jsonPath("$.data.expensesByCurrency[1].currency").value("USD"))
                .andExpect(jsonPath("$.data.expensesByCurrency[1].total").value(23.0))
                .andExpect(jsonPath("$.data.expensesByMonth.length()").value(3))
                .andExpect(jsonPath("$.data.expensesByStore.length()").value(3))
                .andExpect(jsonPath("$.data.mostPurchasedProducts[0].name").value("Coffee"))
                .andExpect(jsonPath("$.data.mostPurchasedProducts[0].totalQuantity").value(3.0))
                .andExpect(jsonPath("$.data.mostPurchasedProducts[0].receiptCount").value(2))
                .andExpect(jsonPath("$.data.expensesComponentsByCurrency.length()").value(1))
                .andExpect(jsonPath("$.data.expensesComponentsByCurrency[0].currency").value("USD"))
                .andExpect(jsonPath("$.data.expensesComponentsByCurrency[0].taxAmount").value(1.0))
                .andExpect(jsonPath("$.data.productsByCategory[0].category").value("Beverages"))
                .andExpect(jsonPath("$.data.productsByCategory[0].totalQuantity").value(2.0));

        mockMvc.perform(get("/v1/receipts/history")
                        .header("Authorization", "Bearer " + token)
                        .param("fromDate", "2026-02-01")
                        .param("toDate", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private String createUser(String prefix) {
        User user = new User();
        user.setFullName("Receipt Query Test");
        user.setEmail(prefix + "-" + UUID.randomUUID() + "@example.test");
        user.setPasswordHash("not-used-by-this-test");
        return userRepository.saveAndFlush(user).getEmail();
    }

    private Long saveReceipt(
            String email,
            String storeName,
            LocalDate purchaseDate,
            String total,
            String currency,
            CreateReceiptProductRequest product) {
        return receiptService.createWithProducts(
                email,
                new CreateReceiptWithProductsRequest(
                        storeName,
                        purchaseDate,
                        new BigDecimal(total),
                        currency,
                        List.of(product))).receiptId();
    }

    private CreateReceiptProductRequest product(String name, String quantity, String unitPrice, String subtotal) {
        return new CreateReceiptProductRequest(
                name,
                new BigDecimal(quantity),
                new BigDecimal(unitPrice),
                new BigDecimal(subtotal));
    }

    private String tokenFor(String email) {
        Instant now = Instant.now();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder()
                        .subject(email)
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(600))
                        .claim("roles", List.of("ROLE_CLIENTE"))
                        .build()))
                .getTokenValue();
    }
}
