package com.ecoloop.dto;

import com.ecoloop.agent.MatchScore;

/** One ranked result of the Semantic Search agent. */
public record RankedListing(
        ListingResponse listing,
        double similarity,
        MatchScore score,
        java.util.Map<String, Object> details
) {
}
