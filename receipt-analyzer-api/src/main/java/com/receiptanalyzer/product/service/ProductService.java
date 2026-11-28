package com.receiptanalyzer.product.service;

import java.util.List;

import com.receiptanalyzer.product.dto.ProductResponse;

public interface ProductService {

    List<ProductResponse> findAllForReceipt(Long receiptId, String userEmail);
}
