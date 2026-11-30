package com.ecoloop.ai;

/** A suggested substitute material with a human-readable explanation. */
public record AlternativeSuggestion(
        String materialName,
        String categoryName,
        String reason,
        int rank
) {
}
