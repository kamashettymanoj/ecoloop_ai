package com.ecoloop.dto;

import com.ecoloop.entity.Match;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

public record MatchResponse(
        Long id,
        ProcurementRequestResponse procurementRequest,
        ListingResponse listing,
        BigDecimal matchScore,
        Map<String, Object> scoreBreakdown,
        String status,
        OffsetDateTime createdAt
) {
    public static MatchResponse from(Match m, ProcurementRequestResponse req, ListingResponse listing) {
        return new MatchResponse(m.getId(), req, listing, m.getMatchScore(),
                m.getScoreBreakdown(), m.getStatus() == null ? null : m.getStatus().name(),
                m.getCreatedAt());
    }
}
