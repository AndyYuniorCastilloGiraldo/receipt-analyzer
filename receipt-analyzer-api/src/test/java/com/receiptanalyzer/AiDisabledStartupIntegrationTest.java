package com.receiptanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

@SpringBootTest(
        properties = {
                "app.ai.enabled=false",
                "spring.ai.model.chat=google-genai",
                "spring.ai.google.genai.api-key="
        })
class AiDisabledStartupIntegrationTest {

    @Autowired
    private Environment environment;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void startsWithoutGeminiCredentialsWhenAiIsDisabled() {
        assertEquals("none", environment.getProperty("spring.ai.model.chat"));
        assertTrue(applicationContext.getBeansOfType(ChatModel.class).isEmpty());
    }
}
