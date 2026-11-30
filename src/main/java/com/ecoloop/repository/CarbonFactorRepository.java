package com.ecoloop.repository;

import com.ecoloop.entity.CarbonFactor;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.Optional;

public interface CarbonFactorRepository extends JpaRepository<CarbonFactor, Long> {

    Optional<CarbonFactor> findByMaterialId(Long materialId);

    Optional<CarbonFactor> findByCategoryId(Long categoryId);
}
