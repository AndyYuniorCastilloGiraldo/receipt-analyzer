package com.receiptanalyzer.product.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.receiptanalyzer.product.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByReceipt_IdAndReceipt_User_EmailIgnoreCaseOrderById(Long receiptId, String email);
}
