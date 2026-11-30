package com.ecoloop.dto;

import com.ecoloop.entity.Transaction;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TransactionResponse(
        Long id,
        Long listingId,
        String materialName,
        Long procurementRequestId,
        Long buyerId,
        String buyerName,
        Long sellerId,
        String sellerName,
        BigDecimal quantity,
        String unit,
        BigDecimal pricePerUnit,
        BigDecimal totalAmount,
        String currency,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime completedAt
) {
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getListing().getId(),
                t.getListing().getMaterialName(),
                t.getProcurementRequest() == null ? null : t.getProcurementRequest().getId(),
                t.getBuyer().getId(), t.getBuyer().getName(),
                t.getSeller().getId(), t.getSeller().getName(),
                t.getQuantity(), t.getUnit() == null ? null : t.getUnit().name(),
                t.getPricePerUnit(), t.getTotalAmount(), t.getCurrency(),
                t.getStatus() == null ? null : t.getStatus().name(),
                t.getCreatedAt(), t.getCompletedAt());
    }
}
