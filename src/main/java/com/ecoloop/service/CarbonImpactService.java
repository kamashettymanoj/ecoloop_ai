package com.ecoloop.service;

import com.ecoloop.dto.CarbonImpactResponse;
import com.ecoloop.entity.*;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.CarbonFactorRepository;
import com.ecoloop.repository.CarbonImpactRepository;
import com.ecoloop.repository.MaterialRepository;
import com.ecoloop.repository.TransactionRepository;
import com.ecoloop.util.UnitConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * AGENT 6 (carbon) — Sustainability Impact Calculator.
 *
 * Deterministic arithmetic ONLY — AI never computes numbers here.
 * Factors are loaded from the configurable carbon_factors table, which
 * records the source of every constant (EPA WARM, recycling LCA,
 * USDA tree carbon — see docs/CARBON_FACTORS.md).
 *
 *   CO₂ saved        = quantity_kg × co2_factor
 *   landfill reduced = quantity_kg × landfill_factor (1.0 = mass conservation)
 *   trees equivalent = quantity_tonne × trees_per_tonne
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CarbonImpactService {

    private static final String METHOD_VERSION = "1.0";

    private final CarbonImpactRepository impactRepository;
    private final CarbonFactorRepository factorRepository;
    private final TransactionRepository transactionRepository;
    private final MaterialRepository materialRepository;

    /** Calculates and persists the impact for a completed transaction (idempotent). */
    @Transactional
    public CarbonImpactResponse calculateForTransaction(Long transactionId) {
        impactRepository.findByTransactionId(transactionId).ifPresent(existing -> {
            throw new com.ecoloop.exception.ConflictException("Carbon impact already calculated for this transaction");
        });
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new NotFoundException("Transaction not found: " + transactionId));

        BigDecimal quantityKg = toKg(transaction.getQuantity(), transaction.getUnit());
        CarbonFactor factor = resolveFactor(transaction.getListing());

        BigDecimal co2 = quantityKg.multiply(factor.getCo2FactorPerKg()).setScale(3, RoundingMode.HALF_UP);
        BigDecimal landfill = quantityKg.multiply(factor.getLandfillFactorPerKg()).setScale(3, RoundingMode.HALF_UP);
        BigDecimal tonnes = toKg(transaction.getQuantity(), transaction.getUnit())
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);
        BigDecimal trees = tonnes.multiply(factor.getTreesPerTonne()).setScale(3, RoundingMode.HALF_UP);

        CarbonImpact impact = new CarbonImpact();
        impact.setTransaction(transaction);
        impact.setCo2SavedKg(co2);
        impact.setLandfillReducedKg(landfill);
        impact.setTreesEquivalent(trees);
        impact.setMethodVersion(METHOD_VERSION);
        impact = impactRepository.save(impact);

        log.info("Carbon impact for transaction {}: CO2={} kg, landfill={} kg, trees={} (factor source: {})",
                transactionId, co2, landfill, trees, factor.getSource());
        return CarbonImpactResponse.from(impact);
    }

    @Transactional(readOnly = true)
    public CarbonImpactResponse getForTransaction(Long transactionId) {
        return CarbonImpactResponse.from(impactRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new NotFoundException(
                        "Carbon impact not found for transaction " + transactionId
                        + " (it may not be completed yet)")));
    }

    /**
     * Factor resolution order: material-specific → category → generic default.
     * Material is resolved via the listing's canonical material reference or
     * the classified material name; falls back to the "Other" category.
     */
    private CarbonFactor resolveFactor(Listing listing) {
        Material material = listing.getMaterial();
        if (material == null && listing.getClassifiedMaterial() != null) {
            material = materialRepository.findByNameIgnoreCase(listing.getClassifiedMaterial()).orElse(null);
        }
        if (material != null) {
            Optional<CarbonFactor> byMaterial = factorRepository.findByMaterialId(material.getId());
            if (byMaterial.isPresent()) {
                return byMaterial.get();
            }
            if (material.getCategory() != null) {
                return factorRepository.findByCategoryId(material.getCategory().getId())
                        .orElseGet(this::defaultFactor);
            }
        }
        if (listing.getCategory() != null) {
            return factorRepository.findByCategoryId(listing.getCategory().getId())
                    .orElseGet(this::defaultFactor);
        }
        return defaultFactor();
    }

    private CarbonFactor defaultFactor() {
        return factorRepository.findAll().stream()
                .filter(f -> f.getCategory() != null
                        && "Other".equalsIgnoreCase(f.getCategory().getName()))
                .findFirst()
                .orElseGet(() -> {
                    // last-resort generic factor (documented constant)
                    CarbonFactor f = new CarbonFactor();
                    f.setCo2FactorPerKg(new BigDecimal("0.5"));
                    f.setLandfillFactorPerKg(BigDecimal.ONE);
                    f.setTreesPerTonne(new BigDecimal("45.93"));
                    f.setSource("Generic default constant");
                    return f;
                });
    }

    private BigDecimal toKg(BigDecimal quantity, Unit unit) {
        BigDecimal kg = UnitConverter.convert(quantity, unit, Unit.KG);
        return kg == null ? quantity : kg;
    }

    @Transactional(readOnly = true)
    public List<CarbonFactor> allFactors() {
        return factorRepository.findAll().stream()
                .sorted(Comparator.comparing(f -> f.getMaterial() == null
                        ? "9999" + (f.getCategory() == null ? "" : f.getCategory().getName())
                        : "0000" + f.getMaterial().getName()))
                .toList();
    }
}
