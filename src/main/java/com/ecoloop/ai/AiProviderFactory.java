package com.ecoloop.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Selects the AI provider from configuration:
 *   ECOLOPO_AI_PROVIDER=local   → deterministic local engine (default)
 *   ECOLOPO_AI_PROVIDER=openai  → OpenAI adapter (falls back to local on failure)
 */
@Component
@RequiredArgsConstructor
public class AiProviderFactory {

    private final LocalAiProvider local;
    private final OpenAiAiProvider openAi;

    @Value("${ecoloop.ai.provider}")
    private String provider;

    public AiProvider get() {
        return "openai".equalsIgnoreCase(provider) ? openAi : local;
    }

    public String activeLabel() {
        return get().providerLabel();
    }
}
