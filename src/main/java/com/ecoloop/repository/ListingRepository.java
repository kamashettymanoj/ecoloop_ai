package com.ecoloop.repository;

import com.ecoloop.entity.Listing;
import com.ecoloop.entity.ListingAvailability;
import com.ecoloop.entity.ListingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ListingRepository extends JpaRepository<Listing, Long> {

    Page<Listing> findByStatusAndAvailability(ListingStatus status,
                                              ListingAvailability availability,
                                              Pageable pageable);

    Page<Listing> findBySellerIdOrderByCreatedAtDesc(Long sellerId, Pageable pageable);

    @Query("""
        select l from Listing l
        where l.status = :status
          and l.availability in :availabilities
          and (:categoryId is null or l.category.id = :categoryId)
          and (:pattern is null or lower(l.materialName) like :pattern
               or lower(l.classifiedMaterial) like :pattern)
        order by l.createdAt desc
        """)
    Page<Listing> search(@Param("status") ListingStatus status,
                         @Param("availabilities") Collection<ListingAvailability> availabilities,
                         @Param("categoryId") Long categoryId,
                         @Param("pattern") String pattern, // "%term%" (lowercased) or null
                         Pageable pageable);

    /** Candidate listings for the Autonomous Procurement Agent. */
    @Query("""
        select l from Listing l
        where l.status = :status
          and l.availability = :availability
          and l.quantity >= :minQuantity
        order by l.createdAt desc
        """)
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"seller", "category", "material"})
    List<Listing> findMatchCandidates(@Param("status") ListingStatus status,
                                      @Param("availability") ListingAvailability availability,
                                      @Param("minQuantity") java.math.BigDecimal minQuantity);

    List<Listing> findBySellerId(Long sellerId);

    long countByStatus(ListingStatus status);

    @Query("select count(l) from Listing l where l.status = :status and l.availability = :availability")
    long countByStatusAndAvailability(ListingStatus status, ListingAvailability availability);

    Optional<Listing> findByIdAndSellerId(Long id, Long sellerId);
}
