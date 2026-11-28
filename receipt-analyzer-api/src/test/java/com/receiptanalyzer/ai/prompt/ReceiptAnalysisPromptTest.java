package com.receiptanalyzer.ai.prompt;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReceiptAnalysisPromptTest {

    private final ReceiptAnalysisPrompt prompt = new ReceiptAnalysisPrompt();

    @Test
    void supportsReceiptsWithoutAssumingAStoreOrCountry() {
        String instructions = prompt.instructions();

        assertTrue(instructions.contains("any merchant"));
        assertTrue(instructions.contains("localized date and total labels"));
        assertTrue(instructions.contains("ISO-8601 yyyy-MM-dd"));
    }

    @Test
    void retryRequestsCarefulReinspectionWithoutGuessing() {
        String instructions = prompt.correctionInstructions("purchaseDate: must not be null");

        assertTrue(instructions.contains("second careful reading"));
        assertTrue(instructions.contains("purchaseDate: must not be null"));
        assertTrue(instructions.contains("Do not fill missing values by guessing."));
    }
}
