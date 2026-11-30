package com.ecoloop.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Environmental impact of a completed transaction.
 * Deterministic arithmetic only — see CarbonImpactService and
 * docs/CARBON_FACTORS.md for the documented factor sources.
 */
@Entity
@Table(name = "carbon_impacts")
@Getter
@Setter
@NoArgsConstructor
public class CarbonImpact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false, unique = true)
    private Transaction transaction;

    @Column(name = "co2_saved_kg", nullable = false, precision = 18, scale = 3)
    private BigDecimal co2SavedKg;

    @Column(name = "landfill_reduced_kg", nullable = false, precision = 18, scale = 3)
    private BigDecimal landfillReducedKg;

    @Column(name = "trees_equivalent", nullable = false, precision = 12, scale = 3)
    private BigDecimal treesEquivalent;

    @Column(name = "method_version", nullable = false, length = 20)
    private String methodVersion;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
