package com.receiptanalyzer.ai.service;

import com.receiptanalyzer.ai.dto.AnalyzedReceiptDto;
import com.receiptanalyzer.ai.dto.ReceiptAnalysisRequest;
import com.receiptanalyzer.ai.dto.ReceiptAnalysisResult;
import org.springframework.web.multipart.MultipartFile;

public interface ReceiptAnalysisService {

    ReceiptAnalysisResult analyze(ReceiptAnalysisRequest request);

    AnalyzedReceiptDto analyzeStructured(ReceiptAnalysisRequest request);

    AnalyzedReceiptDto analyzeStructured(MultipartFile image);
}
