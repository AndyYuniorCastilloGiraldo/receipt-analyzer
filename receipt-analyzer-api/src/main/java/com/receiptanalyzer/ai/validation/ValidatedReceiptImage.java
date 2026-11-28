package com.receiptanalyzer.ai.validation;

public record ValidatedReceiptImage(byte[] bytes, String contentType) {

    public ValidatedReceiptImage {
        bytes = bytes.clone();
    }

    @Override
    public byte[] bytes() {
        return bytes.clone();
    }
}
