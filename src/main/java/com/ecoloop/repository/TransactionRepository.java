package com.ecoloop.repository;

import com.ecoloop.entity.Transaction;
import com.ecoloop.entity.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);

    List<Transaction> findBySellerIdOrderByCreatedAtDesc(Long sellerId);

    Optional<Transaction> findByIdAndBuyerId(Long id, Long buyerId);

    Optional<Transaction> findByIdAndSellerId(Long id, Long sellerId);

    @Query("select t from Transaction t where t.buyer.id = :userId or t.seller.id = :userId order by t.createdAt desc")
    List<Transaction> findInvolvingUser(@Param("userId") Long userId);

    long countByStatus(TransactionStatus status);

    long countBySellerId(Long sellerId);

    long countByBuyerId(Long buyerId);

    @Query("select coalesce(sum(t.totalAmount), 0) from Transaction t where t.seller.id = :sellerId and t.status <> 'CANCELLED'")
    BigDecimal sumRevenueForSeller(@Param("sellerId") Long sellerId);

    @Query("select coalesce(sum(t.totalAmount), 0) from Transaction t where t.status <> 'CANCELLED'")
    BigDecimal sumAllRevenue();

    @Query("select count(t) from Transaction t where t.status = :status and t.seller.id = :sellerId")
    long countByStatusAndSellerId(@Param("status") TransactionStatus status, @Param("sellerId") Long sellerId);
}
