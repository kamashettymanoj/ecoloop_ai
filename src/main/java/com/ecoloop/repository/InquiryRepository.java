package com.ecoloop.repository;

import com.ecoloop.entity.Inquiry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InquiryRepository extends JpaRepository<Inquiry, Long> {

    List<Inquiry> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);

    @Query("select i from Inquiry i where i.listing.seller.id = :sellerId order by i.createdAt desc")
    List<Inquiry> findBySellerIdOrderByCreatedAtDesc(@Param("sellerId") Long sellerId);

    long countByListingSellerIdAndStatus(Long sellerId, com.ecoloop.entity.InquiryStatus status);

    Optional<Inquiry> findByIdAndBuyerId(Long id, Long buyerId);

    @Query("select i from Inquiry i where i.id = :id and i.listing.seller.id = :sellerId")
    Optional<Inquiry> findByIdAndSellerId(@Param("id") Long id, @Param("sellerId") Long sellerId);
}
