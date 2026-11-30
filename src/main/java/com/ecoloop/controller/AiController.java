package com.ecoloop.controller;

import com.ecoloop.agent.AlternativeMaterialAgent;
import com.ecoloop.agent.MaterialClassificationAgent;
import com.ecoloop.agent.SemanticSearchAgent;
import com.ecoloop.ai.AiProviderFactory;
import com.ecoloop.ai.MaterialClassification;
import com.ecoloop.dto.AiAlternativesRequest;
import com.ecoloop.dto.AiClassifyRequest;
import com.ecoloop.dto.AiSearchRequest;
import com.ecoloop.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * AI capabilities exposed through the API.
 * All calls go through the agent layer — never directly to a provider.
 */
@Tag(name = "AI Agents")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final SemanticSearchAgent semanticSearchAgent;
    private final MaterialClassificationAgent classificationAgent;
    private final AlternativeMaterialAgent alternativeMaterialAgent;
    private final AiProviderFactory providerFactory;
    private final CurrentUser currentUser;

    @Operation(summary = "AGENT 2 — Semantic search: natural-language procurement query")
    @PostMapping("/search")
    @PreAuthorize("hasAnyRole('BUYER','SELLER','ADMIN')")
    public SemanticSearchAgent.SemanticSearchResult search(@Valid @RequestBody AiSearchRequest request) {
        var user = currentUser.get();
        int limit = request.limit() == null ? 20 : Math.min(50, Math.max(1, request.limit()));
        return semanticSearchAgent.search(request.query(), request.categoryId(), limit,
                new SemanticSearchAgent.BuyerLocation(user.getLatitude(), user.getLongitude()));
    }

    @Operation(summary = "AGENT 1 — Classify a material description")
    @PostMapping("/classify")
    @PreAuthorize("hasAnyRole('BUYER','SELLER','ADMIN')")
    public MaterialClassification classify(@Valid @RequestBody AiClassifyRequest request) {
        return classificationAgent.classify(request.materialName(), request.description());
    }

    @Operation(summary = "AGENT 4 — Suggest alternative materials")
    @PostMapping("/alternatives")
    @PreAuthorize("hasAnyRole('BUYER','SELLER','ADMIN')")
    public List<Map<String, Object>> alternatives(@Valid @RequestBody AiAlternativesRequest request) {
        return alternativeMaterialAgent.suggestAlternatives(request.material()).stream()
                .map(a -> Map.<String, Object>of(
                        "materialName", a.materialName(),
                        "categoryName", a.categoryName(),
                        "reason", a.reason(),
                        "rank", a.rank(),
                        "note", "Alternative material — not an exact match"))
                .toList();
    }

    @Operation(summary = "Which AI provider is active")
    @PostMapping("/provider")
    @PreAuthorize("hasAnyRole('BUYER','SELLER','ADMIN')")
    public Map<String, String> provider() {
        return Map.of("provider", providerFactory.activeLabel());
    }
}
