package com.ecoloop.agent;

import com.ecoloop.ai.AiProvider;
import com.ecoloop.ai.AiProviderFactory;
import com.ecoloop.ai.ExtractedIntent;
import com.ecoloop.dto.ListingResponse;
import com.ecoloop.dto.RankedListing;
import com.ecoloop.entity.Listing;
import com.ecoloop.entity.ListingAvailability;
import com.ecoloop.entity.ListingStatus;
import com.ecoloop.repository.ListingRepository;
import com.ecoloop.util.HaversineUtil;
import com.ecoloop.util.UnitConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Semantic Search implementation.
 *
 * 1. Extract structured intent from the natural-language query.
 * 2. Embed the query and rank candidates by semantic similarity.
 * 3. APPLY DETERMINISTIC BUSINESS FILTERS (availability, quantity, price,
 *    distance) — similarity never overrides business constraints.
 * 4. Return ranked results together with the extracted intent so the UI
 *    can show the buyer what was understood.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SemanticSearchAgentImpl implements SemanticSearchAgent {

    private final AiProviderFactory providerFactory;
    private final ListingRepository listingRepository;

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public SemanticSearchResult search(String query, Long categoryId, int limit, BuyerLocation buyer) {
        AiProvider provider = providerFactory.get();
        final ExtractedIntent intent = extractIntentSafely(provider, query);

        List<RankedListing> results = listingRepository
                .findMatchCandidates(ListingStatus.ACTIVE, ListingAvailability.AVAILABLE, BigDecimal.ZERO)
                .stream()
                .filter(l -> categoryId == null
                        || (l.getCategory() != null && l.getCategory().getId().equals(categoryId)))
                .filter(l -> passesBusinessFilters(intent, buyer, l))
                .map(l -> {
                    double sim = provider.similarity(query, document(l));
                    return new RankedListing(ListingResponse.from(l), sim, null,
                            Map.of("similarity", Math.round(sim * 1000) / 10.0));
                })
                .filter(r -> r.similarity() >= 0.05) // recall-oriented search floor (measured: exact≈0.58, partial≈0.07–0.33)
                .sorted(Comparator.comparingDouble(RankedListing::similarity).reversed())
                .limit(Math.max(1, limit))
                .toList();
        return new SemanticSearchResult(intent, results);
    }

    private ExtractedIntent extractIntentSafely(AiProvider provider, String query) {
        try {
            return provider.extractIntent(query);
        } catch (Exception ex) {
            log.warn("Intent extraction failed, searching with raw query: {}", ex.getMessage());
            return new ExtractedIntent(null, null, null, null, null, null, null, null, query);
        }
    }

    private boolean passesBusinessFilters(ExtractedIntent intent, BuyerLocation buyer, Listing l) {
        if (intent.quantity() != null) {
            BigDecimal available = toRequestUnit(l.getQuantity(), l.getUnit(), intent.unit());
            if (available == null || available.compareTo(intent.quantity()) < 0) {
                return false;
            }
        }
        if (intent.maxPricePerUnit() != null) {
            BigDecimal price = toRequestUnit(l.getPricePerUnit(), l.getUnit(), intent.unit());
            if (price == null || price.compareTo(intent.maxPricePerUnit()) > 0) {
                return false;
            }
        }
        if (intent.maxDistanceKm() != null && buyer != null && buyer.latitude() != null) {
            if (l.getLatitude() == null || l.getLongitude() == null) {
                return false; // distance requested but listing has no location → cannot verify
            }
            Double distance = HaversineUtil.distanceKm(buyer.latitude(), buyer.longitude(),
                    l.getLatitude(), l.getLongitude());
            if (distance != null && distance > intent.maxDistanceKm().doubleValue()) {
                return false;
            }
        }
        return true;
    }

    private BigDecimal toRequestUnit(BigDecimal value, com.ecoloop.entity.Unit from,
                                     com.ecoloop.entity.Unit to) {
        if (to == null) {
            return value;
        }
        return UnitConverter.convert(value, from, to);
    }

    private String document(Listing l) {
        StringBuilder sb = new StringBuilder(l.getMaterialName());
        if (l.getClassifiedMaterial() != null) {
            sb.append(' ').append(l.getClassifiedMaterial());
        }
        if (l.getDescription() != null) {
            sb.append(' ').append(l.getDescription());
        }
        if (l.getCategory() != null) {
            sb.append(' ').append(l.getCategory().getName());
        }
        return sb.toString();
    }
}
