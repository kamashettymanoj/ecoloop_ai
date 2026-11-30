package com.ecoloop.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

/** Directed edge in the curated substitute-material graph. */
@Entity
@Table(name = "material_alternatives",
        uniqueConstraints = @UniqueConstraint(name = "uq_material_alternatives",
                columnNames = {"material_id", "alternative_material_id"}))
@Getter
@Setter
@NoArgsConstructor
public class MaterialAlternative {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alternative_material_id", nullable = false)
    private Material alternativeMaterial;

    @Column(length = 400)
    private String reason;

    @Column(nullable = false)
    private int rank = 1;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
