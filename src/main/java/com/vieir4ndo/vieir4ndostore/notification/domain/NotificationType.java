package com.vieir4ndo.vieir4ndostore.notification.domain;

/**
 * Types of notifications that can be generated for a user, mostly derived
 * from domain events (e.g. order lifecycle transitions).
 */
public enum NotificationType {
    ORDER_CREATED,
    ORDER_PAID,
    ORDER_SHIPPED,
    ORDER_DELIVERED,
    ORDER_CANCELLED
}

