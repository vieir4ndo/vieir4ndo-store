package com.vieir4ndo.vieir4ndostore.order.command;

import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Command to transition an existing order to a new {@link OrderStatus}.
 *
 * @param orderId           the order being updated
 * @param requesterUsername the username of the authenticated user performing the request
 * @param requesterIsAdmin  whether the requester has ADMIN privileges
 * @param newStatus         the target status
 */
public record UpdateOrderStatusCommand(
        @NotNull Long orderId,
        @NotNull String requesterUsername,
        boolean requesterIsAdmin,
        @NotNull OrderStatus newStatus
) {
}

