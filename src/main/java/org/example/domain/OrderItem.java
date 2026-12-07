package org.example.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItem(
        UUID productId,
        String sku,
        String name,
        BigDecimal unitPrice,
        int quantity
) {
}
