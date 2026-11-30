package com.ecoloop.repository;

import com.ecoloop.entity.ProcurementRequest;
import com.ecoloop.entity.ProcurementRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProcurementRequestRepository extends JpaRepository<ProcurementRequest, Long> {

    Page<ProcurementRequest> findByBuyerIdOrderByCreatedAtDesc(Long buyerId, Pageable pageable);

    /** Active requests considered by the Autonomous Procurement Agent. */
    @Query("""
        select r from ProcurementRequest r
        where r.status = :status
        order by r.createdAt desc
        """)
    List<ProcurementRequest> findActive(@Param("status") ProcurementRequestStatus status);

    Optional<ProcurementRequest> findByIdAndBuyerId(Long id, Long buyerId);

    long countByStatus(ProcurementRequestStatus status);

    @Query("select count(r) from ProcurementRequest r where r.status = :status and r.buyer.id = :buyerId")
    long countActiveByBuyerId(@Param("status") ProcurementRequestStatus status, @Param("buyerId") Long buyerId);
}
