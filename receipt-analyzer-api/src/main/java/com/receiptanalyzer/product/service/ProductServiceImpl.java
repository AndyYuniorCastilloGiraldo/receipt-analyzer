package com.receiptanalyzer.product.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.receiptanalyzer.product.dto.ProductResponse;
import com.receiptanalyzer.product.mapper.ProductMapper;
import com.receiptanalyzer.product.repository.ProductRepository;
import com.receiptanalyzer.receipt.repository.ReceiptRepository;
import com.receiptanalyzer.shared.exception.ResourceNotFoundException;
import com.receiptanalyzer.shared.util.EmailNormalizer;

@Service
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ReceiptRepository receiptRepository;
    private final ProductMapper productMapper;

    public ProductServiceImpl(
            ProductRepository productRepository,
            ReceiptRepository receiptRepository,
            ProductMapper productMapper) {
        this.productRepository = productRepository;
        this.receiptRepository = receiptRepository;
        this.productMapper = productMapper;
    }

    @Override
    public List<ProductResponse> findAllForReceipt(Long receiptId, String userEmail) {
        String normalizedEmail = EmailNormalizer.normalize(userEmail);
        if (!receiptRepository.existsByIdAndUser_EmailIgnoreCase(receiptId, normalizedEmail)) {
            throw new ResourceNotFoundException("Receipt was not found.");
        }
        return productRepository
                .findAllByReceipt_IdAndReceipt_User_EmailIgnoreCaseOrderById(receiptId, normalizedEmail)
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }
}
