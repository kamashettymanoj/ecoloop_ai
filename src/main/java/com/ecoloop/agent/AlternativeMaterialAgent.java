package com.ecoloop.agent;

import com.ecoloop.ai.AlternativeSuggestion;

import java.util.List;

/**
 * AGENT 4 — Alternative Material.
 * Suggests relevant substitutes when the exact requested material is
 * unavailable (e.g. biomass fuel → rice husk, coconut shell, bagasse,
 * wood sawdust). Alternatives are clearly labelled as substitutes, never
 * as exact matches.
 */
public interface AlternativeMaterialAgent {

    /** @param requestedMaterial name or description of the requested material */
    List<AlternativeSuggestion> suggestAlternatives(String requestedMaterial);
}
