package com.vieir4ndo.vieir4ndostore.order.event;

import java.math.BigDecimal;

/**
 * Domain event published whenever a new order is successfully created.
 */
public record OrderCreatedEvent(
        Long orderId,
        String username,
        BigDecimal total
) {
}

