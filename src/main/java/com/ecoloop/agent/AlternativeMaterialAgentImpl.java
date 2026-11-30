package com.ecoloop.agent;

import com.ecoloop.ai.AiProvider;
import com.ecoloop.ai.AiProviderFactory;
import com.ecoloop.ai.AlternativeSuggestion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Alternative Material Agent implementation.
 * Uses the curated substitute graph (database) and/or the LLM provider.
 * Suggestions are always validated against the taxonomy and are presented
 * as SUBSTITUTES — never as exact matches.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlternativeMaterialAgentImpl implements AlternativeMaterialAgent {

    private final AiProviderFactory providerFactory;

    @Override
    public List<AlternativeSuggestion> suggestAlternatives(String requestedMaterial) {
        AiProvider provider = providerFactory.get();
        try {
            return provider.suggestAlternatives(requestedMaterial);
        } catch (Exception ex) {
            log.warn("Alternative material agent degraded: {}", ex.getMessage());
            return List.of();
        }
    }
}
