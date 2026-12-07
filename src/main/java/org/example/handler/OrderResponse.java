package org.example.handler;

import org.example.domain.Order;
import org.example.domain.OrderItem;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String businessKey,
        String ownerUsername,
        String status,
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
    static OrderResponse from(Order order) {
        return new OrderResponse(
                order.id(),
                order.businessKey(),
                order.ownerUsername(),
                order.status().name(),
                order.title(),
                order.description(),
                order.deliveryAddress(),
                order.items(),
                order.totalAmount(),
                order.shippedBy(),
                order.deliveredBy(),
                order.createdAt(),
                order.updatedAt()
        );
    }
}
