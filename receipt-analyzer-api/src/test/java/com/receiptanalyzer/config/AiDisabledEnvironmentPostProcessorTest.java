package com.receiptanalyzer.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

class AiDisabledEnvironmentPostProcessorTest {

    @Test
    void disablesSpringAiAutoConfigurationWhenAiIsOff() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource(
                "test",
                Map.of(
                        "app.ai.enabled", "false",
                        "spring.ai.model.chat", "google-genai")));

        new AiDisabledEnvironmentPostProcessor().postProcessEnvironment(environment, new SpringApplication());

        assertEquals("none", environment.getProperty("spring.ai.model.chat"));
    }
}
