package com.roomly.notification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.roomly.notification.model.NotificationDeliveryLog;

public interface NotificationDeliveryLogRepository extends JpaRepository<NotificationDeliveryLog, Long> {

    List<NotificationDeliveryLog> findByNotificationIdOrderByCreatedAtDesc(Long notificationId);
}
