package com.ecoloop.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Configurable carbon-impact factor per category or per material.
 * Every row records its data source so the calculation is auditable.
 */
@Entity
@Table(name = "carbon_factors")
@Getter
@Setter
@NoArgsConstructor
public class CarbonFactor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id")
    private Material material;

    @Column(name = "co2_factor_per_kg", nullable = false, precision = 12, scale = 6)
    private BigDecimal co2FactorPerKg;

    @Column(name = "landfill_factor_per_kg", nullable = false, precision = 12, scale = 6)
    private BigDecimal landfillFactorPerKg;

    @Column(name = "trees_per_tonne", nullable = false, precision = 12, scale = 6)
    private BigDecimal treesPerTonne;

    @Column(nullable = false, length = 300)
    private String source;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
