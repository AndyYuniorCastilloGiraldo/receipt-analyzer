package com.receiptanalyzer.ai.service;

import com.receiptanalyzer.ai.dto.AnalyzedReceiptDto;
import com.receiptanalyzer.ai.dto.ReceiptAnalysisRequest;
import com.receiptanalyzer.ai.dto.ReceiptAnalysisResult;
import org.springframework.web.multipart.MultipartFile;

public interface ReceiptAnalysisService {

    ReceiptAnalysisResult analyze(ReceiptAnalysisRequest request, String authenticatedEmail);

    AnalyzedReceiptDto analyzeStructured(MultipartFile image, String authenticatedEmail);
}
