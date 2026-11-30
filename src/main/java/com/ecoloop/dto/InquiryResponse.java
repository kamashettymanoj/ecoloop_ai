package com.ecoloop.dto;

import com.ecoloop.entity.Inquiry;

import java.time.OffsetDateTime;

public record InquiryResponse(
        Long id,
        Long listingId,
        String listingTitle,
        Long buyerId,
        String buyerName,
        Long sellerId,
        String message,
        String sellerReply,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static InquiryResponse from(Inquiry i) {
        return new InquiryResponse(
                i.getId(),
                i.getListing().getId(),
                i.getListing().getMaterialName(),
                i.getBuyer().getId(),
                i.getBuyer().getName(),
                i.getListing().getSeller().getId(),
                i.getMessage(),
                i.getSellerReply(),
                i.getStatus() == null ? null : i.getStatus().name(),
                i.getCreatedAt(), i.getUpdatedAt());
    }
}
