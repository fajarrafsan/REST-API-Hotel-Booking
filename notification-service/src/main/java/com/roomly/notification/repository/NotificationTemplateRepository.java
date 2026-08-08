package com.roomly.notification.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.common.messaging.EventType;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.model.NotificationTemplate;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long> {

    @Query("""
            SELECT t FROM NotificationTemplate t
            WHERE t.eventType = :eventType
              AND t.channel = :channel
              AND t.isActive = true
            """)
    Optional<NotificationTemplate> findByEventTypeAndChannelAndIsActiveTrue(
            @Param("eventType") EventType eventType,
            @Param("channel") NotificationChannel channel);

    Optional<NotificationTemplate> findByEventTypeAndChannel(EventType eventType, NotificationChannel channel);

    List<NotificationTemplate> findAllByOrderByEventTypeAscChannelAsc();
}
