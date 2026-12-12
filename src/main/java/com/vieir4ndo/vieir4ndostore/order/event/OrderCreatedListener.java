package com.vieir4ndo.vieir4ndostore.order.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Reacts to {@link OrderCreatedEvent}, e.g. to send notifications or
 * integrate with external systems. Kept simple (logging) for portfolio purposes.
 */
@Slf4j
@Component
public class OrderCreatedListener {

    @Async
    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        log.info("Order #{} created for user '{}' with total {}", event.orderId(), event.username(), event.total());
    }
}

