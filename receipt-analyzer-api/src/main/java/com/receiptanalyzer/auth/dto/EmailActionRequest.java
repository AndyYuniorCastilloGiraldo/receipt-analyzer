package com.receiptanalyzer.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailActionRequest(
        @NotBlank @Size(max = 256) String token) {
}
