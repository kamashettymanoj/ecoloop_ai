package com.ecoloop.ai;

import com.ecoloop.repository.CategoryRepository;
import com.ecoloop.repository.MaterialAlternativeRepository;
import com.ecoloop.repository.MaterialRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Probe: measures real TF-IDF similarity values for representative pairs so
 * thresholds are chosen from data, not guesswork.
 */
@SpringBootTest
@ActiveProfiles("test")
class LocalAiProviderSimilarityProbe {

    @Autowired
    private MaterialRepository materialRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private MaterialAlternativeRepository alternativeRepository;

    @Test
    void measureSimilarities() {
        LocalAiProvider provider = new LocalAiProvider(materialRepository, categoryRepository, alternativeRepository);
        String[] queries = {
                "Need low-cost biomass for making particle board within 100 km",
                "Need 300 kg of wood sawdust within 50 km for particle board manufacturing",
                "wood sawdust",
                "biomass fuel",
                "plastic scrap for recycling",
        };
        String[] docs = {
                "Wood Sawdust fine brown powder from furniture cutting particle board biofuel",
                "Rice Husk clean rice husk from milling biofuel briquettes biomass",
                "Plastic Scrap mixed plastic waste recycling",
        };
        for (String q : queries) {
            for (String d : docs) {
                System.out.printf("sim(%-70s | %-60s) = %.3f%n",
                        q.substring(0, Math.min(68, q.length())), d.substring(0, Math.min(58, d.length())),
                        provider.similarity(q, d));
            }
        }
        assertTrue(true);
    }
}
