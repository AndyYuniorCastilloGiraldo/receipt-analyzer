package com.receiptanalyzer.ai.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import tools.jackson.databind.ObjectMapper;

import com.receiptanalyzer.shared.exception.BusinessException;

class ReceiptAnalysisMapperTest {

    private final ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory();
    private final ReceiptAnalysisMapper mapper = new ReceiptAnalysisMapper(
            new ObjectMapper(),
            new SpringValidatorAdapter(validatorFactory.getValidator()));

    @AfterEach
    void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void parsesStructuredReceiptAndProductValues() {
        String json = """
                {
                  "storeName":"Market",
                  "purchaseDate":"2026-01-15",
                  "total":12.50,
                  "currency":"USD",
                  "products":[
                    {"name":"Milk","quantity":2,"unitPrice":6.25,"subtotal":12.50}
                  ]
                }
                """;

        var result = mapper.toStructuredResult(json);

        assertEquals("Market", result.storeName());
        assertEquals(LocalDate.of(2026, 1, 15), result.purchaseDate());
        assertEquals(new BigDecimal("12.50"), result.total());
        assertEquals(new BigDecimal("2"), result.products().getFirst().quantity());
    }

    @Test
    void rejectsMalformedGeminiJson() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> mapper.toStructuredResult("not json"));

        assertEquals(502, exception.getStatus().value());
    }

    @Test
    void rejectsIncompleteOrUnknownGeminiFieldsInsteadOfSavingGuesses() {
        String incomplete = """
                {
                  "storeName":null,
                  "purchaseDate":null,
                  "total":null,
                  "currency":null,
                  "products":[
                    {"name":null,"quantity":null,"unitPrice":null,"subtotal":null}
                  ]
                }
                """;

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> mapper.toStructuredResult(incomplete));

        assertEquals(502, exception.getStatus().value());
    }

    @Test
    void parsesOptionalReceiptAndProductDetailsWithoutLosingCommercialFields() {
        String json = """
                {
                  "storeName":"Market",
                  "purchaseDate":"2026-01-15",
                  "total":12.50,
                  "currency":"PEN",
                  "merchantTaxId":"20123456789",
                  "merchantAddress":"Av. Comercio 123",
                  "purchaseTime":"14:32:10",
                  "receiptNumber":"F001-123",
                  "receiptType":"Factura",
                  "subtotal":10.59,
                  "taxAmount":1.91,
                  "discounts":0,
                  "tip":0,
                  "paymentMethod":"Efectivo",
                  "observations":"Venta mostrador",
                  "additionalData":{"caja":"Caja 04"},
                  "products":[
                    {"name":"Manzana roja","quantity":2,"unit":"kg","unitPrice":5.30,
                     "subtotal":10.60,"discount":0.01,"taxAmount":1.91,"category":"Frutas",
                     "additionalData":{"origen":"Local"}}
                  ]
                }
                """;

        var result = mapper.toStructuredResult(json);
        var createRequest = mapper.toCreateRequest(result);

        assertEquals("20123456789", result.merchantTaxId());
        assertEquals("Av. Comercio 123", result.merchantAddress());
        assertEquals("14:32:10", result.purchaseTime().toString());
        assertEquals(new BigDecimal("1.91"), result.taxAmount());
        assertEquals("kg", result.products().getFirst().unit());
        assertEquals("Frutas", result.products().getFirst().category());
        assertEquals("Caja 04", createRequest.additionalData().get("caja"));
        assertEquals("Local", createRequest.products().getFirst().additionalData().get("origen"));
        assertTrue(createRequest.products().getFirst().taxAmount().compareTo(new BigDecimal("1.91")) == 0);
    }
}
