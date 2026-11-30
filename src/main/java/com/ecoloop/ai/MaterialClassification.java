package com.ecoloop.ai;

// import java.math.BigDecimal;

/**
 * Structured classification produced from a seller's material description.
 * The material name is always validated against the canonical taxonomy.
 */
public record MaterialClassification(
        String materialName,
        String categoryName,
        double confidence,
        String method          // "LOCAL" or "OPENAI"
) {
}
