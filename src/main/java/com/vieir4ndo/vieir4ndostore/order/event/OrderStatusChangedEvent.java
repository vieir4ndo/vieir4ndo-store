package com.vieir4ndo.vieir4ndostore.order.event;

import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;

/**
 * Domain event published whenever an order transitions to a new status.
 */
public record OrderStatusChangedEvent(
        Long orderId,
        String username,
        OrderStatus previousStatus,
        OrderStatus newStatus
) {
}

