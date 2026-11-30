package com.ecoloop.ai;

import com.ecoloop.entity.Frequency;
import com.ecoloop.entity.Unit;
import com.ecoloop.repository.CategoryRepository;
import com.ecoloop.repository.MaterialAlternativeRepository;
import com.ecoloop.repository.MaterialRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AI evaluation tests — the six AI capabilities must behave as documented
 * (spec §7): classification of the exact spec example, intent extraction,
 * alternatives, and similarity ranking sanity.
 */
@SpringBootTest
@ActiveProfiles("test")
class LocalAiProviderTest {

    @Autowired
    private MaterialRepository materialRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private MaterialAlternativeRepository alternativeRepository;

    private LocalAiProvider provider() {
        return new LocalAiProvider(materialRepository, categoryRepository, alternativeRepository);
    }

    // ---------- AGENT 1: Material Classification ----------

    @Test
    void classifiesSpecExampleDescription() {
        // Spec example: "Fine brown powder from furniture cutting." → Wood Sawdust / Biomass
        MaterialClassification c = provider().classify("Fine brown powder from furniture cutting", null);
        assertEquals("Wood Sawdust", c.materialName());
        assertEquals("Biomass", c.categoryName());
        assertTrue(c.confidence() > 0.5, "confidence should be meaningful");
    }

    @Test
    void classifiesAliasInput() {
        MaterialClassification c = provider().classify("rice hull waste", null);
        assertEquals("Rice Husk", c.materialName());
    }

    @Test
    void unknownMaterialFallsBackToOther() {
        MaterialClassification c = provider().classify("mystery goo substance", "xyzzy");
        assertNotNull(c);
        assertEquals("Other", c.categoryName());
    }

    @Test
    void exactNameMatchGivesHighConfidence() {
        MaterialClassification c = provider().classify("Wood Sawdust", "anything");
        assertEquals(0.99, c.confidence(), 0.001);
    }

    // ---------- AGENT 2: Intent extraction ----------

    @Test
    void extractsQuantityAndUnit() {
        ExtractedIntent i = provider().extractIntent("Need 300 kg of wood sawdust within 50 km");
        assertEquals(0, new BigDecimal("300").compareTo(i.quantity()));
        assertEquals(Unit.KG, i.unit());
        assertEquals(0, new BigDecimal("50").compareTo(i.maxDistanceKm()));
    }

    @Test
    void extractsMaterialAndPurpose() {
        ExtractedIntent i = provider().extractIntent("Need low-cost biomass for making particle board");
        assertEquals("Wood Sawdust", i.materialName());
        assertEquals("particle board", i.purpose());
    }

    @Test
    void extractsFrequencyAndBudget() {
        ExtractedIntent i = provider().extractIntent("Monthly supply of coconut shell, max Rs. 15 per kg");
        assertEquals(Frequency.MONTHLY, i.frequency());
        assertEquals(new BigDecimal("15"), i.maxPricePerUnit());
        assertEquals("Coconut Shell", i.materialName());
    }

    @Test
    void emptyQueryDoesNotThrow() {
        ExtractedIntent i = provider().extractIntent("");
        assertNotNull(i);
        assertNull(i.materialName());
    }

    // ---------- AGENT 4: Alternatives ----------

    @Test
    void suggestsAlternativesForWoodSawdust() {
        List<AlternativeSuggestion> alts = provider().suggestAlternatives("Wood Sawdust");
        assertFalse(alts.isEmpty(), "curated graph must contain sawdust alternatives");
        List<String> names = alts.stream().map(AlternativeSuggestion::materialName).toList();
        assertTrue(names.contains("Rice Husk"));
        assertTrue(names.contains("Sugarcane Bagasse"));
        // never suggests the material itself
        assertFalse(names.contains("Wood Sawdust"));
        // each alternative has an explanation
        assertTrue(alts.stream().allMatch(a -> a.reason() != null && !a.reason().isBlank()));
    }

    @Test
    void unknownMaterialHasNoAlternatives() {
        assertTrue(provider().suggestAlternatives("completely unknown material").isEmpty());
    }

    // ---------- Semantic similarity sanity ----------

    @Test
    void similarityOrdersExactOverPartialOverNone() {
        LocalAiProvider p = provider();
        double exact = p.similarity("wood sawdust", "Wood Sawdust fine powder particle board");
        double partial = p.similarity("biomass fuel", "Rice Husk biofuel biomass"); // shared: biomass
        double none = p.similarity("plastic scrap recycling", "wood sawdust fine powder");
        assertTrue(exact > partial, "exact should rank first (exact=" + exact + ", partial=" + partial + ")");
        assertTrue(partial > none, "partial should rank above unrelated (partial=" + partial + ", none=" + none + ")");
        assertEquals(1.0, p.similarity("wood sawdust", "wood sawdust"), 0.001);
    }

    @Test
    void similarityIsSymmetricAndInRange() {
        LocalAiProvider p = provider();
        double a = p.similarity("biomass fuel", "Rice Husk for biofuel");
        double b = p.similarity("Rice Husk for biofuel", "biomass fuel");
        assertEquals(a, b, 1e-9);
        assertTrue(a >= 0 && a <= 1);
    }
}
