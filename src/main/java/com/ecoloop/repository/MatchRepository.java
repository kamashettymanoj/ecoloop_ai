package com.ecoloop.repository;

import com.ecoloop.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByProcurementRequestIdAndListingId(Long requestId, Long listingId);

    boolean existsByProcurementRequestIdAndListingId(Long requestId, Long listingId);

    List<Match> findByProcurementRequestIdOrderByMatchScoreDesc(Long requestId);

    List<Match> findByProcurementRequestBuyerIdOrderByCreatedAtDesc(Long buyerId);

    @Query("""
        select m from Match m
        where m.procurementRequest.buyer.id = :buyerId
          and (:requestId is null or m.procurementRequest.id = :requestId)
        order by m.matchScore desc, m.createdAt desc
        """)
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {
            "procurementRequest", "procurementRequest.buyer", "procurementRequest.category",
            "listing", "listing.seller", "listing.category", "listing.material"})
    List<Match> findForBuyer(@Param("buyerId") Long buyerId, @Param("requestId") Long requestId);

    long countByProcurementRequestBuyerId(Long buyerId);

    @Query("select count(m) from Match m where m.listing.seller.id = :sellerId")
    long countForSeller(@Param("sellerId") Long sellerId);

    long countByProcurementRequestId(Long requestId);
}
