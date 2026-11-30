package com.ecoloop.dto;

import com.ecoloop.entity.Listing;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import java.util.*;

/** Public listing view. Never exposes internal entity state beyond intent. */
public record ListingResponse(
        Long id,
        String materialName,
        String classifiedMaterial,
        String classifiedCategory,
        String classificationMethod,
        String categoryName,
        String description,
        BigDecimal quantity,
        String unit,
        String quality,
        BigDecimal pricePerUnit,
        String currency,
        String location,
        BigDecimal latitude,
        BigDecimal longitude,
        String availability,
        String status,
        List<String> images,
        SellerSummary seller,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ListingResponse from(Listing l) {
        boolean classified = "LOCAL".equals(l.getClassificationMethod())
                || "OPENAI".equals(l.getClassificationMethod());
        return new ListingResponse(
                l.getId(),
                l.getMaterialName(),
                classified ? l.getClassifiedMaterial() : null,
                l.getClassifiedCategory(),
                l.getClassificationMethod(),
                l.getCategory() == null ? null : l.getCategory().getName(),
                l.getDescription(),
                l.getQuantity(),
                l.getUnit() == null ? null : l.getUnit().name(),
                l.getQuality(),
                l.getPricePerUnit(),
                l.getCurrency(),
                l.getLocation(),
                l.getLatitude(),
                l.getLongitude(),
                l.getAvailability() == null ? null : l.getAvailability().name(),
                l.getStatus() == null ? null : l.getStatus().name(),
                l.getImages(),
                l.getSeller() == null ? null : SellerSummary.from(l.getSeller()),
                l.getCreatedAt(),
                l.getUpdatedAt());
    }
}
