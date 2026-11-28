package com.receiptanalyzer.receipt.mapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Component
public class ReceiptAdditionalDataMapper {

    private static final Pattern SENSITIVE_FIELD = Pattern.compile(
            "(?i)(cvv|cvc|security.?code|card.?number|credit.?card|debit.?card|"
                    + "bank|iban|routing.?number|account.?number|password|credential|secret|token|"
                    + "customer|client|consumer|email|phone|mobile|personal.?id|passport|dni)");
    private static final Pattern SENSITIVE_VALUE = Pattern.compile(
            "(?i)(\\b\\d{12,19}\\b|\\b[\\w.+-]+@[\\w.-]+\\.[A-Za-z]{2,}\\b|"
                    + "\\b(cvv|cvc|security code|password|account number|card number)\\b)");

    private static final TypeReference<Map<String, String>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public ReceiptAdditionalDataMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String toJson(Map<String, String> additionalData) {
        Map<String, String> sanitized = sanitize(additionalData);
        if (sanitized.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(sanitized);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Receipt additional data could not be serialized.", exception);
        }
    }

    public Map<String, String> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return sanitize(objectMapper.readValue(json, MAP_TYPE));
        } catch (JacksonException exception) {
            throw new IllegalStateException("Stored receipt additional data is invalid.", exception);
        }
    }

    public Map<String, String> sanitize(Map<String, String> additionalData) {
        if (additionalData == null || additionalData.isEmpty()) {
            return Map.of();
        }

        Map<String, String> safeData = new LinkedHashMap<>();
        additionalData.forEach((key, value) -> {
            if (key == null || value == null) {
                return;
            }
            String normalizedKey = key.trim();
            String normalizedValue = value.trim();
            if (normalizedKey.isEmpty()
                    || normalizedKey.length() > 80
                    || normalizedValue.isEmpty()
                    || normalizedValue.length() > 500
                    || SENSITIVE_FIELD.matcher(normalizedKey).find()
                    || SENSITIVE_VALUE.matcher(normalizedValue).find()) {
                return;
            }
            safeData.put(normalizedKey, normalizedValue);
        });
        return Map.copyOf(safeData);
    }

    public String sanitizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > 500 || SENSITIVE_VALUE.matcher(normalized).find()) {
            return null;
        }
        return normalized;
    }
}
