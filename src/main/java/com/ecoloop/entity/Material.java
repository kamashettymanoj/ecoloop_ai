package com.ecoloop.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Canonical material vocabulary used by the Material Classification Agent
 * (target labels), Semantic Search (embedding corpus) and the Alternative
 * Material Agent (substitute graph).
 */
@Entity
@Table(name = "materials")
@Getter
@Setter
@NoArgsConstructor
public class Material {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // EAGER: the AI engine (classification/similarity/alternatives) reads the
    // category of every material outside any transaction — lazy would break it.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, unique = true, length = 160)
    private String name;

  @JdbcTypeCode(SqlTypes.JSON)
@Column(columnDefinition = "json",nullable = false)
private List<String> aliases;

  @JdbcTypeCode(SqlTypes.JSON)
@Column(columnDefinition = "json",nullable = false)
private List<String> typicalUses;

    @Column(length = 600)
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
