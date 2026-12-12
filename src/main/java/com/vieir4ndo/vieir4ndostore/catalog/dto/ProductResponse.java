package com.vieir4ndo.vieir4ndostore.catalog.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        boolean active,
        Integer stockQuantity,
        CategoryResponse category
) {
}

