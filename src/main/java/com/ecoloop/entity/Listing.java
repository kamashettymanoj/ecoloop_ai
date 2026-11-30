package com.ecoloop.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "listings")
@Getter
@Setter
@NoArgsConstructor
public class Listing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id")
    private Material material;

    @Column(name = "material_name", nullable = false, length = 160)
    private String materialName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Unit unit;

    @Column(length = 50)
    private String quality;

    @Column(name = "price_per_unit", nullable = false, precision = 18, scale = 2)
    private BigDecimal pricePerUnit;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Column(length = 255)
    private String location;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ListingAvailability availability = ListingAvailability.AVAILABLE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ListingStatus status = ListingStatus.ACTIVE;

    /** Standardized material name produced by the classification agent. */
    @Column(name = "classified_material", length = 160)
    private String classifiedMaterial;

    @Column(name = "classified_category", length = 120)
    private String classifiedCategory;

    /** NONE | LOCAL | OPENAI — how the classification was produced. */
    @Column(name = "classification_method", nullable = false, length = 50)
    private String classificationMethod = "NONE";

    // @Column(nullable = false)
    // private String[] images = {};
    @JdbcTypeCode(SqlTypes.JSON)
@Column(columnDefinition = "json")
private List<String> images;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
