package com.vieir4ndo.vieir4ndostore.catalog.dto;

import jakarta.validation.constraints.NotNull;

public record StockAdjustmentRequest(
        @NotNull Integer quantity
) {
}

