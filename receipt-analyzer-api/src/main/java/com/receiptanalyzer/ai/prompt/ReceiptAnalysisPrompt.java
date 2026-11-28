package com.receiptanalyzer.ai.prompt;

import org.springframework.stereotype.Component;

@Component
public class ReceiptAnalysisPrompt {

    public String instructions() {
        return """
                Extract the visible merchant name, transaction date (not due date), final total,
                currency, and every purchased product from this receipt for any merchant, language,
                or format. Recognize common localized date and total labels.
                Extract the merchant's RUC/tax ID and business address (never the customer's),
                purchase time, receipt number and type, subtotal, IGV/tax, discounts, tip, payment
                method, printed observations, and useful commercial fields when visible.
                For every product, extract its complete printed name, quantity, unit, unit price,
                line total, discount, tax, category, and other useful printed product details.
                Return exactly one JSON object using this schema:
                {"storeName":"string","purchaseDate":"yyyy-MM-dd","total":0.00,"currency":"USD",
                "merchantTaxId":"string or null","merchantAddress":"string or null",
                "purchaseTime":"HH:mm:ss or null","receiptNumber":"string or null",
                "receiptType":"string or null","subtotal":0.00,"taxAmount":0.00,
                "discounts":0.00,"tip":0.00,"paymentMethod":"string or null",
                "observations":"string or null","additionalData":{"commercial label":"value"},
                "products":[{"name":"string","quantity":1,"unit":"string or null",
                "unitPrice":0.00,"subtotal":0.00,"discount":0.00,"taxAmount":0.00,
                "category":"string or null","additionalData":{"product detail":"value"}}]}.

                Use JSON strings for text, ISO-8601 yyyy-MM-dd for the purchase date, uppercase
                three-letter ISO currency codes, HH:mm:ss for time, and JSON numbers with a decimal
                point and no currency symbols or thousands separators. Include every printed product
                and its printed quantity, unit, unit price, line total, discounts, taxes and category.
                Use null for absent, unreadable, or ambiguous scalar values; use an empty object for
                additionalData when no safe commercial details are available. Never guess, infer, or
                calculate missing values. Do not extract customer names, addresses, phone numbers,
                email addresses, personal IDs, card numbers, CVV/CVC/security codes, bank/account
                details, passwords, credentials, or authentication/authorization secrets. Payment
                method may be a general label (cash, card, transfer, or a named payment service), but
                never include account identifiers, card digits, authorization codes, or bank details.
                Keep the merchant RUC/tax ID and business address: those are commercial details.
                The output must be parseable JSON: no Markdown fences, comments, trailing commas,
                or text before or after the object. Do not add keys or explanations.
                """;
    }

    public String correctionInstructions(String validationIssues) {
        return instructions() + """

                This is a second careful reading of the same receipt. The previous extraction
                failed validation for these reasons: %s
                Re-examine the original image, especially the receipt header and date area, and
                correct only values that are clearly visible. Return the complete JSON object
                again using the exact schema and JSON-only output rules above. Do not fill missing values by guessing.
                """.formatted(validationIssues);
    }
}
