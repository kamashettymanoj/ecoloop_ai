package com.ecoloop.agent;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Explainable recommendation result: an overall score (0–100) plus the
 * per-component breakdown shown to the user (material %, distance %,
 * price %, quantity %, availability, rating, quality).
 */
public record MatchScore(BigDecimal score, Map<String, Object> breakdown) {
}
