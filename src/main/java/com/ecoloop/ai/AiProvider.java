package com.ecoloop.ai;

/**
 * Pluggable AI capability provider. Two implementations:
 *  - {@code OpenAiAiProvider}: real LLM + embeddings service (requires OPENAI_API_KEY)
 *  - {@code LocalAiProvider}: deterministic fallback engine (taxonomy + TF-IDF + curated graph)
 *
 * Business code never calls this interface directly — agents
 * (MaterialClassificationAgent, SemanticSearchAgent, ...) own the calls and
 * always validate/fallback. Never trust arbitrary provider output.
 */
public interface AiProvider {

    /** Classify a material description into the canonical taxonomy. */
    MaterialClassification classify(String materialName, String description);

    /** Extract structured procurement intent from a natural-language query. */
    ExtractedIntent extractIntent(String query);

    /** Suggest substitutes for a material; empty when none are known. */
    java.util.List<AlternativeSuggestion> suggestAlternatives(String materialName);

    /** Embedding vector for semantic similarity (cosine). */
    double[] embed(String text);

    /**
     * Semantic similarity (0..1) between a query and a document, computed in
     * the provider's own vector space. Deterministic business filters are
     * applied separately — similarity never overrides business constraints.
     */
    double similarity(String queryText, String docText);

    /** Human-readable label of the active provider ("Local engine" / "OpenAI"). */
    String providerLabel();
}
