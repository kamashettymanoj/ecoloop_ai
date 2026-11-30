package com.ecoloop.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ListingRequest(
        @NotBlank(message = "Material name is required")
        @Size(max = 160, message = "Material name must be at most 160 characters")
        String materialName,

        Long categoryId,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.01", message = "Quantity must be positive")
        BigDecimal quantity,

        @NotBlank(message = "Unit is required")
        String unit, // KG | TONNE | M3 | LITRE | PIECE | BAG | ROLL

        @Size(max = 50, message = "Quality must be at most 50 characters")
        String quality,

        @NotNull(message = "Price per unit is required (seller-defined)")
        @DecimalMin(value = "0", message = "Price must not be negative")
        BigDecimal pricePerUnit,

        @Size(max = 8)
        String currency,

        @Size(max = 255)
        String location,

        @DecimalMin(value = "-90", message = "Latitude out of range")
        @DecimalMax(value = "90", message = "Latitude out of range")
        BigDecimal latitude,

        @DecimalMin(value = "-180", message = "Longitude out of range")
        @DecimalMax(value = "180", message = "Longitude out of range")
        BigDecimal longitude,

        String availability, // AVAILABLE | RESERVED | SOLD
        String status        // ACTIVE | INACTIVE
) {
}
