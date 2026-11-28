package com.receiptanalyzer.product.mapper;

import org.springframework.stereotype.Component;

import com.receiptanalyzer.product.dto.ProductResponse;
import com.receiptanalyzer.product.entity.Product;
import com.receiptanalyzer.receipt.mapper.ReceiptAdditionalDataMapper;
import com.receiptanalyzer.receipt.dto.CreateReceiptProductRequest;
import com.receiptanalyzer.receipt.entity.Receipt;

@Component
public class ProductMapper {

    private final ReceiptAdditionalDataMapper additionalDataMapper;

    public ProductMapper(ReceiptAdditionalDataMapper additionalDataMapper) {
        this.additionalDataMapper = additionalDataMapper;
    }

    public Product toEntity(CreateReceiptProductRequest request, Receipt receipt) {
        Product product = new Product();
        product.setName(request.name().trim());
        product.setQuantity(request.quantity());
        product.setUnitPrice(request.unitPrice());
        product.setSubtotal(request.subtotal());
        product.setUnit(trimToNull(request.unit()));
        product.setDiscount(request.discount());
        product.setTaxAmount(request.taxAmount());
        product.setCategory(trimToNull(request.category()));
        product.setAdditionalData(additionalDataMapper.toJson(request.additionalData()));
        receipt.addProduct(product);
        return product;
    }

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getQuantity(),
                product.getUnitPrice(),
                product.getSubtotal(),
                product.getUnit(),
                product.getDiscount(),
                product.getTaxAmount(),
                product.getCategory(),
                additionalDataMapper.fromJson(product.getAdditionalData()));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
