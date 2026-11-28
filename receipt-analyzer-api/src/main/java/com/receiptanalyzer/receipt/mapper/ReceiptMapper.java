package com.receiptanalyzer.receipt.mapper;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.receiptanalyzer.receipt.dto.CreateReceiptRequest;
import com.receiptanalyzer.receipt.dto.CreateReceiptWithProductsRequest;
import com.receiptanalyzer.receipt.dto.ReceiptResponse;
import com.receiptanalyzer.receipt.entity.Receipt;
import com.receiptanalyzer.user.entity.User;

@Component
public class ReceiptMapper {

    private final ReceiptAdditionalDataMapper additionalDataMapper;

    public ReceiptMapper(ReceiptAdditionalDataMapper additionalDataMapper) {
        this.additionalDataMapper = additionalDataMapper;
    }

    public Receipt toEntity(CreateReceiptRequest request, User user) {
        Receipt receipt = new Receipt();
        receipt.setStoreName(request.storeName().trim());
        receipt.setPurchaseDate(request.purchaseDate());
        receipt.setTotal(request.total());
        receipt.setCurrency(request.currency().toUpperCase(Locale.ROOT));
        applyAdditionalReceiptFields(
                receipt,
                request.merchantTaxId(),
                request.merchantAddress(),
                request.purchaseTime(),
                request.receiptNumber(),
                request.receiptType(),
                request.subtotal(),
                request.taxAmount(),
                request.discounts(),
                request.tip(),
                request.paymentMethod(),
                request.observations(),
                request.additionalData());
        receipt.setUser(user);
        return receipt;
    }

    public Receipt toEntity(CreateReceiptWithProductsRequest request, User user) {
        Receipt receipt = new Receipt();
        receipt.setStoreName(request.storeName().trim());
        receipt.setPurchaseDate(request.purchaseDate());
        receipt.setTotal(request.total());
        receipt.setCurrency(request.currency().toUpperCase(Locale.ROOT));
        applyAdditionalReceiptFields(
                receipt,
                request.merchantTaxId(),
                request.merchantAddress(),
                request.purchaseTime(),
                request.receiptNumber(),
                request.receiptType(),
                request.subtotal(),
                request.taxAmount(),
                request.discounts(),
                request.tip(),
                request.paymentMethod(),
                request.observations(),
                request.additionalData());
        receipt.setUser(user);
        return receipt;
    }

    public ReceiptResponse toResponse(Receipt receipt) {
        return new ReceiptResponse(
                receipt.getId(),
                receipt.getStoreName(),
                receipt.getPurchaseDate(),
                receipt.getTotal(),
                receipt.getCurrency(),
                receipt.getCreatedAt(),
                receipt.getMerchantTaxId(),
                receipt.getMerchantAddress(),
                receipt.getPurchaseTime(),
                receipt.getReceiptNumber(),
                receipt.getReceiptType(),
                receipt.getSubtotal(),
                receipt.getTaxAmount(),
                receipt.getDiscounts(),
                receipt.getTip(),
                additionalDataMapper.sanitizePaymentMethod(receipt.getPaymentMethod()),
                additionalDataMapper.sanitizeText(receipt.getObservations()),
                additionalDataMapper.fromJson(receipt.getAdditionalData()));
    }

    private void applyAdditionalReceiptFields(
            Receipt receipt,
            String merchantTaxId,
            String merchantAddress,
            LocalTime purchaseTime,
            String receiptNumber,
            String receiptType,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal discounts,
            BigDecimal tip,
            String paymentMethod,
            String observations,
            Map<String, String> additionalData) {
        receipt.setMerchantTaxId(trimToNull(merchantTaxId));
        receipt.setMerchantAddress(trimToNull(merchantAddress));
        receipt.setPurchaseTime(purchaseTime);
        receipt.setReceiptNumber(trimToNull(receiptNumber));
        receipt.setReceiptType(trimToNull(receiptType));
        receipt.setSubtotal(subtotal);
        receipt.setTaxAmount(taxAmount);
        receipt.setDiscounts(discounts);
        receipt.setTip(tip);
        receipt.setPaymentMethod(additionalDataMapper.sanitizePaymentMethod(paymentMethod));
        receipt.setObservations(additionalDataMapper.sanitizeText(observations));
        receipt.setAdditionalData(additionalDataMapper.toJson(additionalData));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
