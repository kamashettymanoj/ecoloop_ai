package com.ecoloop.agent;

import com.ecoloop.ai.ExtractedIntent;
import com.ecoloop.dto.RankedListing;

import java.math.BigDecimal;
import java.util.List;

/**
 * AGENT 2 — Semantic Search.
 * Natural-language procurement search: extract structured intent, embed the
 * query, find candidates, apply deterministic business filters and rank.
 */
public interface SemanticSearchAgent {

    record BuyerLocation(BigDecimal latitude, BigDecimal longitude) {
    }

    record SemanticSearchResult(ExtractedIntent intent, List<RankedListing> results) {
    }

    /**
     * @param query       buyer's natural-language request
     * @param categoryId  optional category filter (null = all)
     * @param limit       max results
     * @param buyer       buyer's profile coordinates (used for distance filters)
     */
    SemanticSearchResult search(String query, Long categoryId, int limit, BuyerLocation buyer);
}
