package com.receiptanalyzer.config;

import java.io.IOException;
import java.io.InputStream;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiConnectionProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

@Configuration
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiConfig {

    @Bean
    @ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
    public Client googleGenAiClient(
            GoogleGenAiConnectionProperties properties,
            @Value("${app.ai.http-timeout-millis:15000}") int timeoutMillis) throws IOException {
        Assert.isTrue(timeoutMillis > 0, "Gemini HTTP timeout must be greater than zero.");
        Client.Builder builder = Client.builder();
        boolean hasApiKey = StringUtils.hasText(properties.getApiKey());
        boolean hasProject = StringUtils.hasText(properties.getProjectId());
        boolean hasLocation = StringUtils.hasText(properties.getLocation());
        boolean hasVertexConfiguration = hasProject && hasLocation;
        boolean useVertexAi = properties.isVertexAi() || (!hasApiKey && hasVertexConfiguration);

        if (useVertexAi) {
            Assert.isTrue(
                    hasVertexConfiguration,
                    "Vertex AI requires both project-id and location.");
            builder.project(properties.getProjectId())
                    .location(properties.getLocation())
                    .vertexAI(true);
            if (properties.getCredentialsUri() != null) {
                try (InputStream credentials = properties.getCredentialsUri().getInputStream()) {
                    builder.credentials(GoogleCredentials.fromStream(credentials));
                }
            }
        } else if (hasApiKey) {
            Assert.isTrue(
                    !"disabled".equals(properties.getApiKey()),
                    "Set GEMINI_API_KEY when AI_ENABLED=true.");
            builder.apiKey(properties.getApiKey());
        } else {
            throw new IllegalStateException(
                    "Configure an API key for Gemini Developer API or project-id and location for Vertex AI.");
        }

        HttpRetryOptions retryOptions = HttpRetryOptions.builder()
                .attempts(1)
                .initialDelay(0.0)
                .maxDelay(0.0)
                .expBase(2.0)
                .jitter(0.0)
                .build();
        builder.httpOptions(HttpOptions.builder()
                .timeout(timeoutMillis)
                .retryOptions(retryOptions)
                .build());
        return builder.build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
    public ChatClient receiptChatClient(ChatModel chatModel) {
        return ChatClient.create(chatModel);
    }
}
