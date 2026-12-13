package com.vieir4ndo.vieir4ndostore.notification.dto;

import com.vieir4ndo.vieir4ndostore.notification.domain.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String message,
        boolean read,
        Instant createdAt
) {
}

