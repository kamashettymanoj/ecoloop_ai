package com.ecoloop.agent;

import com.ecoloop.ai.AiProvider;
import com.ecoloop.ai.AiProviderFactory;
import com.ecoloop.ai.MaterialClassification;
import com.ecoloop.entity.Listing;
import com.ecoloop.repository.ListingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Material Classification Agent implementation.
 * Pipeline: provider call → validation (provider guarantees taxonomy match)
 * → map onto listing → persist. Any provider failure degrades gracefully:
 * the listing stays fully usable and keeps classificationMethod=NONE.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialClassificationAgentImpl implements MaterialClassificationAgent {

    private final AiProviderFactory providerFactory;
    private final ListingRepository listingRepository;

    @Override
    @Transactional
    public Listing classifyListing(Listing listing) {
        try {
            MaterialClassification result = classify(listing.getMaterialName(), listing.getDescription());
            if (result.materialName() != null) {
                listing.setClassifiedMaterial(result.materialName());
                listing.setClassifiedCategory(result.categoryName());
                listing.setClassificationMethod(result.method());
            }
        } catch (Exception ex) {
            log.warn("Classification agent degraded for listing {}: {}", listing.getId(), ex.getMessage());
            listing.setClassificationMethod("NONE");
        }
        return listingRepository.save(listing);
    }

    @Override
    public MaterialClassification classify(String materialName, String description) {
        AiProvider provider = providerFactory.get();
        try {
            return provider.classify(materialName, description);
        } catch (Exception ex) {
            log.warn("AI provider classification failed ({}): {} — marking unclassified",
                    provider.providerLabel(), ex.getMessage());
            return new MaterialClassification(null, "Other", 0.0, "NONE");
        }
    }
}
