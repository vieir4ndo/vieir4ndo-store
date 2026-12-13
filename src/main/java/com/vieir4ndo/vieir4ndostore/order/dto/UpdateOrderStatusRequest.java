package com.vieir4ndo.vieir4ndostore.order.dto;

import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull OrderStatus status
) {
}

