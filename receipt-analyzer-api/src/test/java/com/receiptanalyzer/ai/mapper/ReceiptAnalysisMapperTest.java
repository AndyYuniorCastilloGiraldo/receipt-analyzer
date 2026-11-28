package com.receiptanalyzer.ai.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
}
