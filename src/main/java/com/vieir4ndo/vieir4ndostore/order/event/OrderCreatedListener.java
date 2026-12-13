package com.vieir4ndo.vieir4ndostore.order.event;

import com.vieir4ndo.vieir4ndostore.notification.domain.NotificationType;
import com.vieir4ndo.vieir4ndostore.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Reacts to {@link OrderCreatedEvent}, persisting an in-app notification for
 * the user and logging the event. This is where integrations with external
 * systems (e-mail, push notifications) would also be plugged in.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreatedListener {

    private final NotificationService notificationService;

    @Async
    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        log.info("Order #{} created for user '{}' with total {}", event.orderId(), event.username(), event.total());

        String message = "Your order #%d was created successfully. Total: %s".formatted(event.orderId(), event.total());
        notificationService.notify(event.username(), NotificationType.ORDER_CREATED, message);
    }
}



