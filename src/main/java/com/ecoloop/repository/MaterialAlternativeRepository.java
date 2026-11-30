package com.ecoloop.repository;

import com.ecoloop.entity.MaterialAlternative;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaterialAlternativeRepository extends JpaRepository<MaterialAlternative, Long> {

    @EntityGraph(attributePaths = {"material", "alternativeMaterial", "alternativeMaterial.category"})
    List<MaterialAlternative> findByMaterialIdOrderByRankAsc(Long materialId);
}
