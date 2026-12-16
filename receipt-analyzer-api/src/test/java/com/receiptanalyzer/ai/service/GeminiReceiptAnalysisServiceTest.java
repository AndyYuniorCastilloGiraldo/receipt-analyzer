package com.receiptanalyzer.ai.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.mock.web.MockMultipartFile;

import com.receiptanalyzer.ai.dto.ReceiptAnalysisRequest;
import com.receiptanalyzer.ai.mapper.ReceiptAnalysisMapper;
import com.receiptanalyzer.ai.prompt.ReceiptAnalysisPrompt;
import com.receiptanalyzer.ai.validation.ReceiptImageValidator;
import com.receiptanalyzer.shared.exception.BusinessException;

class GeminiReceiptAnalysisServiceTest {

    private ChatClient chatClient;
    private GeminiReceiptAnalysisService analysisService;
    private AiUsageService aiUsageService;

    @BeforeEach
    void setUp() {
        chatClient = mock(ChatClient.class);
        aiUsageService = mock(AiUsageService.class);
        analysisService = new GeminiReceiptAnalysisService(
                chatClient,
                new ReceiptAnalysisPrompt(),
                mock(ReceiptAnalysisMapper.class),
                new ReceiptImageValidator(),
                aiUsageService);
    }

    @Test
    void jsonEndpointRejectsMimeSpoofingBeforeCallingGemini() throws IOException {
        byte[] pngBytes = createPng();
        ReceiptAnalysisRequest request = new ReceiptAnalysisRequest(pngBytes, "image/jpeg");

        assertThrows(
                BusinessException.class,
                () -> analysisService.analyze(request, "owner@example.com"));

        verifyNoInteractions(chatClient);
        verifyNoInteractions(aiUsageService);
    }

    @Test
    void multipartEndpointRejectsDamagedImageBeforeCallingGemini() {
        MockMultipartFile damagedImage = new MockMultipartFile(
                "image",
                "receipt.png",
                "image/png",
                new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});

        assertThrows(
                BusinessException.class,
                () -> analysisService.analyzeStructured(damagedImage, "owner@example.com"));

        verifyNoInteractions(chatClient);
        verifyNoInteractions(aiUsageService);
    }

    private byte[] createPng() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return bytes.toByteArray();
    }
}
