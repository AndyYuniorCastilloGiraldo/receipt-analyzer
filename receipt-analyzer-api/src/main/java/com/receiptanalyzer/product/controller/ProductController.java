package com.receiptanalyzer.product.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.receiptanalyzer.product.dto.ProductResponse;
import com.receiptanalyzer.product.service.ProductService;
import com.receiptanalyzer.shared.constants.ApiRoutes;
import com.receiptanalyzer.shared.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping(ApiRoutes.RECEIPTS + "/{receiptId}/products")
@SecurityRequirement(name = "bearerAuth")
@Validated
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(
            summary = "List products from a receipt owned by the authenticated user",
            description = "Includes optional unit, discount, tax, category and commercial fields. "
                    + "Sensitive payment and customer data is not persisted or returned.")
    public ApiResponse<List<ProductResponse>> findAllForReceipt(
            Authentication authentication,
            @PathVariable @Positive Long receiptId) {
        List<ProductResponse> products = productService.findAllForReceipt(receiptId, authentication.getName());
        return ApiResponse.success(HttpStatus.OK, "Products retrieved", products);
    }
}
