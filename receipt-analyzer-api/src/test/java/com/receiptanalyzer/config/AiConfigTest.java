package com.receiptanalyzer.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.genai.Client;
import org.junit.jupiter.api.Test;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiConnectionProperties;

class AiConfigTest {

    @Test
    void buildsGeminiDeveloperClientWithConfiguredHttpControls() throws Exception {
        GoogleGenAiConnectionProperties properties = new GoogleGenAiConnectionProperties();
        properties.setApiKey("test-only-api-key");

        Client client = new AiConfig().googleGenAiClient(properties, 15_000);

        assertNotNull(client);
        assertNotNull(client.models);
    }
}
