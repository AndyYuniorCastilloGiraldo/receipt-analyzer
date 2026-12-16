package com.receiptanalyzer.ai.service;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;

import com.receiptanalyzer.ai.dto.ReceiptAnalysisRequest;
import com.receiptanalyzer.ai.dto.ReceiptAnalysisResult;
import com.receiptanalyzer.ai.dto.AnalyzedReceiptDto;
import com.receiptanalyzer.ai.mapper.ReceiptAnalysisMapper;
import com.receiptanalyzer.ai.prompt.ReceiptAnalysisPrompt;
import com.receiptanalyzer.ai.validation.ReceiptImageValidator;
import com.receiptanalyzer.ai.validation.ValidatedReceiptImage;
import com.receiptanalyzer.shared.exception.BusinessException;
import org.springframework.web.multipart.MultipartFile;

@Service
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class GeminiReceiptAnalysisService implements ReceiptAnalysisService {

    private static final Logger LOGGER = LoggerFactory.getLogger(GeminiReceiptAnalysisService.class);

    private static final Set<String> SUPPORTED_IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp");

    private final ChatClient chatClient;
    private final ReceiptAnalysisPrompt prompt;
    private final ReceiptAnalysisMapper mapper;
    private final ReceiptImageValidator imageValidator;
    private final AiUsageService aiUsageService;

    public GeminiReceiptAnalysisService(
            ChatClient chatClient,
            ReceiptAnalysisPrompt prompt,
            ReceiptAnalysisMapper mapper,
            ReceiptImageValidator imageValidator,
            AiUsageService aiUsageService) {
        this.chatClient = chatClient;
        this.prompt = prompt;
        this.mapper = mapper;
        this.imageValidator = imageValidator;
        this.aiUsageService = aiUsageService;
    }

    @Override
    public ReceiptAnalysisResult analyze(ReceiptAnalysisRequest request, String authenticatedEmail) {
        ValidatedReceiptImage image = imageValidator.validate(request.image(), request.contentType());
        aiUsageService.consumeDailyRequest(authenticatedEmail);
        return mapper.toResult(requestGemini(image, prompt.instructions(), "initial"));
    }

    @Override
    public AnalyzedReceiptDto analyzeStructured(MultipartFile image, String authenticatedEmail) {
        long startedAt = System.nanoTime();
        boolean successful = false;
        try {
            ValidatedReceiptImage validatedImage = imageValidator.validate(image);
            aiUsageService.consumeDailyRequest(authenticatedEmail);
            successful = true;
            return analyzeStructured(validatedImage);
        } finally {
            LOGGER.info(
                    "receipt.analysis.image_validation.completed outcome={} total_ms={}",
                    successful ? "success" : "failure",
                    (System.nanoTime() - startedAt) / 1_000_000);
        }
    }

    private AnalyzedReceiptDto analyzeStructured(ValidatedReceiptImage image) {
        String firstResponse = requestGemini(image, prompt.instructions(), "initial");
        try {
            return mapper.toStructuredResult(firstResponse);
        } catch (BusinessException exception) {
            if (!HttpStatus.BAD_GATEWAY.equals(exception.getStatus())) {
                throw exception;
            }
            LOGGER.info("receipt.analysis.gemini.correction_retry.started");
            String retryResponse = requestGemini(
                    image,
                    prompt.correctionInstructions(exception.getMessage()),
                    "correction");
            return mapper.toStructuredResult(retryResponse);
        }
    }

    private String requestGemini(
            ValidatedReceiptImage validatedImage,
            String systemInstructions,
            String attempt) {
        long startedAt = System.nanoTime();
        boolean successful = false;
        String contentType = validatedImage.contentType();
        byte[] imageBytes = validatedImage.bytes();
        ByteArrayResource image = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return "receipt-image";
            }
        };
        try {
            String modelOutput = chatClient.prompt()
                    .system(systemInstructions)
                    .user(user -> user
                            .text("Analyze the attached receipt image.")
                            .media(MimeTypeUtils.parseMimeType(contentType), image))
                    .call()
                    .content();

            if (modelOutput == null || modelOutput.isBlank()) {
                throw new BusinessException(
                        "The AI provider returned an empty analysis.",
                        HttpStatus.BAD_GATEWAY);
            }
            successful = true;
            return modelOutput;
        } finally {
            LOGGER.info(
                    "receipt.analysis.gemini.call.completed attempt={} outcome={} elapsed_ms={} image_bytes={}",
                    attempt,
                    successful ? "success" : "failure",
                    (System.nanoTime() - startedAt) / 1_000_000,
                    imageBytes.length);
        }
    }
}
