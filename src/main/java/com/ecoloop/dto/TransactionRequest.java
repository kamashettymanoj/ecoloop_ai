package com.ecoloop.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransactionRequest(
        @NotNull(message = "Listing id is required")
        Long listingId,

        Long procurementRequestId,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.01", message = "Quantity must be positive")
        BigDecimal quantity,

        @NotNull(message = "Price per unit is required")
        @DecimalMin(value = "0", message = "Price must not be negative")
        BigDecimal pricePerUnit
) {
}
