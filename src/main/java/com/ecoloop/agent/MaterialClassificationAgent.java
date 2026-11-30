package com.ecoloop.agent;

import com.ecoloop.ai.MaterialClassification;
import com.ecoloop.entity.Listing;

/**
 * AGENT 1 — Material Classification.
 * Standardizes a seller's material description into the canonical taxonomy
 * (e.g. "fine brown powder from furniture cutting" → Wood Sawdust / Biomass).
 * Always validates provider output and provides fallback behavior.
 */
public interface MaterialClassificationAgent {

    /**
     * Classifies the listing's material and persists the standardized
     * material/category onto the listing. Never throws on AI failure —
     * the listing remains usable with classificationMethod=NONE.
     */
    Listing classifyListing(Listing listing);

    /** Classify a free-text description without persisting. */
    MaterialClassification classify(String materialName, String description);
}
