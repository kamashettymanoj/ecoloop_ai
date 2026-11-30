package com.ecoloop.dto;

import com.ecoloop.entity.ProcurementRequest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ProcurementRequestResponse(
        Long id,
        String materialName,
        String categoryName,
        BigDecimal quantity,
        String unit,
        BigDecimal maxPricePerUnit,
        BigDecimal maxDistanceKm,
        String frequency,
        String quality,
        String location,
        BigDecimal latitude,
        BigDecimal longitude,
        String status,
        String notes,
        int matchCount,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ProcurementRequestResponse from(ProcurementRequest r, int matchCount) {
        return new ProcurementRequestResponse(
                r.getId(), r.getMaterialName(),
                r.getCategory() == null ? null : r.getCategory().getName(),
                r.getQuantity(), r.getUnit() == null ? null : r.getUnit().name(),
                r.getMaxPricePerUnit(), r.getMaxDistanceKm(),
                r.getFrequency() == null ? null : r.getFrequency().name(),
                r.getQuality(), r.getLocation(), r.getLatitude(), r.getLongitude(),
                r.getStatus() == null ? null : r.getStatus().name(),
                r.getNotes(), matchCount, r.getCreatedAt(), r.getUpdatedAt());
    }
}
