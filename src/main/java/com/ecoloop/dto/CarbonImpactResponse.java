package com.ecoloop.dto;

import com.ecoloop.entity.CarbonImpact;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CarbonImpactResponse(
        Long transactionId,
        BigDecimal co2SavedKg,
        BigDecimal landfillReducedKg,
        BigDecimal treesEquivalent,
        String methodVersion,
        OffsetDateTime createdAt
) {
    public static CarbonImpactResponse from(CarbonImpact c) {
        return new CarbonImpactResponse(c.getTransaction().getId(), c.getCo2SavedKg(),
                c.getLandfillReducedKg(), c.getTreesEquivalent(), c.getMethodVersion(), c.getCreatedAt());
    }
}
