package com.ecoloop.service;

import com.ecoloop.dto.NotificationResponse;
import com.ecoloop.entity.Notification;
import com.ecoloop.entity.NotificationType;
import com.ecoloop.entity.User;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.NotificationRepository;
import com.ecoloop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * AGENT 5 — Notification.
 * Persists typed notifications with read/unread state. Duplicate prevention:
 * a business key (dedupeKey) is stored UNIQUE in the database, so the same
 * event can never notify twice (e.g. "match:12:34", "inquiry:5:9").
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    /**
     * Creates a notification; silently skips when the dedupe key already exists.
     * Runs in a NEW transaction so a notification failure can never roll back
     * the match that triggered it (autonomous agent robustness).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Notification create(Long recipientId, NotificationType type, String title,
                               String message, String link, String dedupeKey) {
        if (dedupeKey != null && notificationRepository.existsByDedupeKey(dedupeKey)) {
            log.debug("Duplicate notification skipped (dedupeKey={})", dedupeKey);
            return null;
        }
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new NotFoundException("Recipient not found"));
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setLink(link);
        n.setDedupeKey(dedupeKey);
        try {
            return notificationRepository.save(n);
        } catch (DataIntegrityViolationException ex) {
            // race with a concurrent identical notification — treat as duplicate
            log.debug("Duplicate notification suppressed by constraint (dedupeKey={})", dedupeKey);
            return null;
        }
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> listForUser(Long userId, int page, int size) {
        return notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(userId,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findByIdAndRecipientId(notificationId, userId)
                .orElseThrow(() -> new NotFoundException("Notification not found"));
        n.setRead(true);
        return NotificationResponse.from(notificationRepository.save(n));
    }

    @Transactional
    public long markAllRead(Long userId) {
        return notificationRepository.markAllRead(userId);
    }
}
