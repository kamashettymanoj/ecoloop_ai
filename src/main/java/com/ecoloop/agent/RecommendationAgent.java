package com.ecoloop.agent;

import com.ecoloop.entity.Listing;
import com.ecoloop.entity.ProcurementRequest;

/**
 * AGENT 3 — Recommendation.
 * Computes an explainable match score (0–100) for a request–listing pair
 * using: material similarity, distance, price, quantity, availability,
 * seller reliability and buyer preferences. Deterministic — no random scores.
 */
public interface RecommendationAgent {

    MatchScore score(ProcurementRequest request, Listing listing);
}
