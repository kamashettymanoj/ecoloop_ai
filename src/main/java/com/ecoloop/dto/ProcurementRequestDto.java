package com.ecoloop.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProcurementRequestDto(
        @NotBlank(message = "Material is required")
        @Size(max = 160)
        String materialName,

        Long categoryId,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.01", message = "Quantity must be positive")
        BigDecimal quantity,

        @NotBlank(message = "Unit is required")
        String unit,

        @NotNull(message = "Maximum price per unit is required")
        @DecimalMin(value = "0", message = "Maximum price must not be negative")
        BigDecimal maxPricePerUnit,

        @DecimalMin(value = "0", message = "Maximum distance must not be negative")
        BigDecimal maxDistanceKm,

        String frequency, // ONE_TIME | MONTHLY | QUARTERLY | YEARLY

        @Size(max = 50)
        String quality,

        @Size(max = 255)
        String location,

        @DecimalMin(value = "-90") @DecimalMax(value = "90")
        BigDecimal latitude,

        @DecimalMin(value = "-180") @DecimalMax(value = "180")
        BigDecimal longitude,

        @Size(max = 1000)
        String notes,

        String status // ACTIVE | DEACTIVATED | COMPLETED
) {
}
