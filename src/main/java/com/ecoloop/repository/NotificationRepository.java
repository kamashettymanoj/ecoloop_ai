package com.ecoloop.repository;

import com.ecoloop.entity.Notification;
import com.ecoloop.entity.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByRecipientIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    long countByRecipientIdAndReadFalse(Long userId);

    Optional<Notification> findByIdAndRecipientId(Long id, Long userId);

    Optional<Notification> findByDedupeKey(String dedupeKey);

    boolean existsByDedupeKey(String dedupeKey);

    @Modifying
    @Query("update Notification n set n.read = true where n.recipient.id = :userId and n.read = false")
    int markAllRead(@Param("userId") Long userId);

    long countByRecipientId(Long userId);

    @Query("select count(n) from Notification n where n.recipient.id = :userId and n.type = :type and n.read = false")
    long countUnreadByType(@Param("userId") Long userId, @Param("type") NotificationType type);
}
