package com.vieir4ndo.vieir4ndostore.order.event;

import com.vieir4ndo.vieir4ndostore.notification.domain.NotificationType;
import com.vieir4ndo.vieir4ndostore.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Reacts to {@link OrderStatusChangedEvent}, persisting an in-app
 * notification and triggering side effects based on the new order status
 * (e.g. invoicing, shipment notifications, feedback requests). Kept simple
 * (logging + notification) for portfolio purposes, but illustrates where
 * integrations with external systems (email, payment gateway, logistics)
 * would be plugged in.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderStatusChangedListener {

    private final NotificationService notificationService;

    @Async
    @EventListener
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        NotificationType type = switch (event.newStatus()) {
            case PAID -> NotificationType.ORDER_PAID;
            case SHIPPED -> NotificationType.ORDER_SHIPPED;
            case DELIVERED -> NotificationType.ORDER_DELIVERED;
            case CANCELLED -> NotificationType.ORDER_CANCELLED;
            default -> null;
        };

        switch (event.newStatus()) {
            case PAID -> log.info("Order #{} paid by '{}'. Triggering invoice generation.",
                    event.orderId(), event.username());
            case SHIPPED -> log.info("Order #{} shipped. Notifying user '{}' with tracking info.",
                    event.orderId(), event.username());
            case DELIVERED -> log.info("Order #{} delivered. Requesting feedback from user '{}'.",
                    event.orderId(), event.username());
            case CANCELLED -> log.info("Order #{} cancelled (was {}). Stock restocked, notifying user '{}'.",
                    event.orderId(), event.previousStatus(), event.username());
            default -> log.info("Order #{} status changed from {} to {}.",
                    event.orderId(), event.previousStatus(), event.newStatus());
        }

        if (type != null) {
            String message = buildMessage(event);
            notificationService.notify(event.username(), type, message);
        }
    }

    private String buildMessage(OrderStatusChangedEvent event) {
        return switch (event.newStatus()) {
            case PAID -> "Your order #%d payment was confirmed.".formatted(event.orderId());
            case SHIPPED -> "Your order #%d has been shipped.".formatted(event.orderId());
            case DELIVERED -> "Your order #%d was delivered. Enjoy!".formatted(event.orderId());
            case CANCELLED -> "Your order #%d was cancelled.".formatted(event.orderId());
            default -> "Your order #%d status changed to %s.".formatted(event.orderId(), event.newStatus());
        };
    }
}


