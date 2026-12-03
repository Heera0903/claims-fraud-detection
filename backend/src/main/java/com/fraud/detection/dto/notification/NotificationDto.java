package com.fraud.detection.dto.notification;

import com.fraud.detection.entity.Notification;

import java.time.Instant;

public record NotificationDto(
        Long id,
        Long userId,
        String type,
        String title,
        String message,
        boolean read,
        Instant createdAt
) {

    public static NotificationDto from(Notification notification) {
        return new NotificationDto(
                notification.getId(),
                notification.getUserId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
