package com.ecoloop.repository;

import com.ecoloop.entity.CarbonImpact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface CarbonImpactRepository extends JpaRepository<CarbonImpact, Long> {

    Optional<CarbonImpact> findByTransactionId(Long transactionId);

    @Query("select coalesce(sum(c.co2SavedKg), 0) from CarbonImpact c")
    BigDecimal sumCo2Saved();

    @Query("select coalesce(sum(c.landfillReducedKg), 0) from CarbonImpact c")
    BigDecimal sumLandfillReduced();

    @Query("select coalesce(sum(c.treesEquivalent), 0) from CarbonImpact c")
    BigDecimal sumTreesEquivalent();

    @Query("""
        select coalesce(sum(c.co2SavedKg), 0) from CarbonImpact c
        where c.transaction.buyer.id = :userId or c.transaction.seller.id = :userId
        """)
    BigDecimal sumCo2SavedForUser(@Param("userId") Long userId);

    @Query("""
        select coalesce(sum(c.landfillReducedKg), 0) from CarbonImpact c
        where c.transaction.buyer.id = :userId or c.transaction.seller.id = :userId
        """)
    BigDecimal sumLandfillForUser(@Param("userId") Long userId);

    @Query("""
        select coalesce(sum(c.treesEquivalent), 0) from CarbonImpact c
        where c.transaction.buyer.id = :userId or c.transaction.seller.id = :userId
        """)
    BigDecimal sumTreesForUser(@Param("userId") Long userId);
}
