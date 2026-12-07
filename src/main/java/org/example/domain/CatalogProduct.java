package org.example.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CatalogProduct(
        UUID id,
        String sku,
        String name,
        String category,
        BigDecimal price,
        String description,
        String imageUrl,
        boolean inStock,
        Instant createdAt
) {
}
