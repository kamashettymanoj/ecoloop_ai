package com.ecoloop.agent;

import com.ecoloop.ai.AiProvider;
import com.ecoloop.ai.AiProviderFactory;
import com.ecoloop.entity.Listing;
import com.ecoloop.entity.ProcurementRequest;
import com.ecoloop.entity.TransactionStatus;
import com.ecoloop.repository.TransactionRepository;
import com.ecoloop.util.HaversineUtil;
import com.ecoloop.util.TextUtil;
import com.ecoloop.util.UnitConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Recommendation Agent implementation — deterministic, explainable scoring.
 *
 * Overall = 0.30·material + 0.20·price + 0.20·distance + 0.15·quantity
 *         + 0.10·sellerReliability + 0.05·quality   (each 0–100)
 *
 * Every component is computed from real data (semantic similarity,
 * haversine distance, seller transaction history) and stored in the match
 * breakdown so the buyer can see WHY a match scored as it did.
 */
@Service
@RequiredArgsConstructor
public class RecommendationAgentImpl implements RecommendationAgent {

    private final AiProviderFactory providerFactory;
    private final TransactionRepository transactionRepository;

    @Override
    public MatchScore score(ProcurementRequest request, Listing listing) {
        AiProvider provider = providerFactory.get();

        double materialPct = materialSimilarity(provider, request, listing);
        double pricePct = priceScore(request, listing);
        double distancePct = distanceScore(request, listing);
        double quantityPct = quantityScore(request, listing);
        double reliabilityPct = sellerReliability(listing);
        double qualityPct = qualityScore(request, listing);

        double overall = 0.30 * materialPct + 0.20 * pricePct + 0.20 * distancePct
                + 0.15 * quantityPct + 0.10 * reliabilityPct + 0.05 * qualityPct;
        overall = Math.max(0, Math.min(100, overall));

        Map<String, Object> breakdown = new LinkedHashMap<>();
        breakdown.put("materialMatch", round(materialPct));
        breakdown.put("price", round(pricePct));
        breakdown.put("distance", round(distancePct));
        breakdown.put("quantity", round(quantityPct));
        breakdown.put("sellerReliability", round(reliabilityPct));
        breakdown.put("quality", round(qualityPct));
        breakdown.put("weights", Map.of(
                "material", 0.30, "price", 0.20, "distance", 0.20,
                "quantity", 0.15, "sellerReliability", 0.10, "quality", 0.05));
        breakdown.put("provider", provider.providerLabel());

        return new MatchScore(BigDecimal.valueOf(overall).setScale(1, RoundingMode.HALF_UP), breakdown);
    }

    private double materialSimilarity(AiProvider provider, ProcurementRequest request, Listing listing) {
        String reqDoc = request.getMaterialName();
        String listDoc = listing.getMaterialName();
        if (listing.getClassifiedMaterial() != null) {
            listDoc = listing.getClassifiedMaterial() + " " + listDoc;
        }
        if (TextUtil.normalize(reqDoc).equals(TextUtil.normalize(listDoc))) {
            return 100;
        }
        double sim = provider.similarity(reqDoc, listDoc);
        return Math.max(0, Math.min(100, sim * 100));
    }

    private double priceScore(ProcurementRequest request, Listing listing) {
        BigDecimal max = request.getMaxPricePerUnit();
        if (max == null || max.signum() <= 0) {
            return 80; // no budget constraint declared
        }
        BigDecimal price = listing.getPricePerUnit();
        if (price == null) {
            return 60;
        }
        // convert listing price to the request unit (KG ↔ TONNE) — RATE direction!
        BigDecimal priceInRequestUnit = price;
        if (listing.getUnit() != request.getUnit()) {
            BigDecimal converted = UnitConverter.convertRate(price, listing.getUnit(), request.getUnit());
            if (converted == null) {
                return 50; // units incomparable — cannot verify budget
            }
            priceInRequestUnit = converted;
        }
        if (priceInRequestUnit.compareTo(max) > 0) {
            return 0; // over budget — normally filtered before scoring
        }
        BigDecimal ratio = priceInRequestUnit.divide(max, 4, RoundingMode.HALF_UP);
        // price == max → 60; price <= 80% of max → 100
        return Math.max(60, Math.min(100, 100 - 40 * (ratio.doubleValue() - 0.8) / 0.2));
    }

    private double distanceScore(ProcurementRequest request, Listing listing) {
        Double distance = HaversineUtil.distanceKm(request.getLatitude(), request.getLongitude(),
                listing.getLatitude(), listing.getLongitude());
        double maxKm = request.getMaxDistanceKm() == null ? 100 : request.getMaxDistanceKm().doubleValue();
        if (distance == null) {
            return request.getLatitude() == null ? 80 : 40; // request without coords: unverified; request with coords but listing without: poor
        }
        if (distance <= maxKm * 0.5) {
            return 100;
        }
        return Math.max(0, Math.min(100, 100 * (1 - (distance - maxKm * 0.5) / (maxKm * 0.5))));
    }

    private double quantityScore(ProcurementRequest request, Listing listing) {
        BigDecimal reqQty = request.getQuantity();
        BigDecimal listQty = listing.getQuantity();
        BigDecimal listInRequestUnit = listQty;
        if (listing.getUnit() != request.getUnit()) {
            BigDecimal converted = UnitConverter.convert(listQty, listing.getUnit(), request.getUnit());
            if (converted == null) {
                return 0; // incomparable units
            }
            listInRequestUnit = converted;
        }
        BigDecimal ratio = listInRequestUnit.divide(reqQty, 4, RoundingMode.HALF_UP);
        if (ratio.doubleValue() >= 1.2) {
            return 100;
        }
        if (ratio.doubleValue() >= 1.0) {
            return 60 + 40 * (ratio.doubleValue() - 1.0) / 0.2;
        }
        return 0; // insufficient quantity — normally filtered before scoring
    }

    private double sellerReliability(Listing listing) {
        long completed = transactionRepository.countByStatusAndSellerId(TransactionStatus.COMPLETED,
                listing.getSeller().getId());
        if (completed >= 5) {
            return 100;
        }
        if (completed >= 3) {
            return 90;
        }
        if (completed >= 1) {
            return 80;
        }
        return 70; // new seller — neutral baseline, never zero
    }

    private double qualityScore(ProcurementRequest request, Listing listing) {
        if (request.getQuality() == null || request.getQuality().isBlank()) {
            return 90; // buyer has no quality preference
        }
        if (listing.getQuality() == null || listing.getQuality().isBlank()) {
            return 70; // quality not declared by seller
        }
        return TextUtil.normalize(request.getQuality()).contains(TextUtil.normalize(listing.getQuality()))
                || TextUtil.normalize(listing.getQuality()).contains(TextUtil.normalize(request.getQuality()))
                ? 100 : 0; // conflicting grades — normally filtered before scoring
    }

    private double round(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
