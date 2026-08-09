package com.roomly.notification.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.common.messaging.EventType;
import com.roomly.notification.model.DeliveryStatus;
import com.roomly.notification.model.Notification;
import com.roomly.notification.model.NotificationChannel;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndIsReadFalseOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndNotificationTypeOrderByCreatedAtDesc(
            Long userId, EventType notificationType, Pageable pageable);

    long countByUserIdAndIsReadFalse(Long userId);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    boolean existsByEventIdAndChannelAndUserId(String eventId, NotificationChannel channel, Long userId);

    List<Notification> findTop50ByChannelAndDeliveryStatusAndAttemptCountLessThanAndUpdatedAtBeforeOrderByUpdatedAtAsc(
            NotificationChannel channel,
            DeliveryStatus deliveryStatus,
            int attemptCount,
            LocalDateTime updatedBefore);

    @Query("""
            SELECT n FROM Notification n
            WHERE n.channel = :channel
              AND n.deliveryStatus IN :statuses
              AND n.attemptCount < :maxAttempts
              AND n.updatedAt < :updatedBefore
            ORDER BY n.updatedAt ASC
            """)
    List<Notification> findEmailRetryCandidates(
            @Param("channel") NotificationChannel channel,
            @Param("statuses") List<DeliveryStatus> statuses,
            @Param("maxAttempts") int maxAttempts,
            @Param("updatedBefore") LocalDateTime updatedBefore,
            Pageable pageable);

    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.isRead = true, n.readAt = CURRENT_TIMESTAMP, n.updatedAt = CURRENT_TIMESTAMP
            WHERE n.userId = :userId AND n.isRead = false
            """)
    int markAllAsRead(@Param("userId") Long userId);

    @Query("""
            SELECT n FROM Notification n
            WHERE (:userId IS NULL OR n.userId = :userId)
              AND (:notificationType IS NULL OR n.notificationType = :notificationType)
              AND (:channel IS NULL OR n.channel = :channel)
            ORDER BY n.createdAt DESC, n.id DESC
            """)
    Page<Notification> search(
            @Param("userId") Long userId,
            @Param("notificationType") EventType notificationType,
            @Param("channel") NotificationChannel channel,
            Pageable pageable);
}
