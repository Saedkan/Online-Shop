package org.example.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Order(
        UUID id,
        String businessKey,
        String ownerUsername,
        OrderStatus status,
        String title,
        String description,
        String deliveryAddress,
        List<OrderItem> items,
        BigDecimal totalAmount,
        String shippedBy,
        String deliveredBy,
        Instant createdAt,
        Instant updatedAt
) {
}
