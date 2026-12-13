package org.example.persistence;

import org.example.domain.Order;
import org.example.domain.OrderItem;

import java.util.List;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static Order toDomain(OrderEntity entity) {
        List<OrderItem> items = entity.getItems().stream()
                .map(i -> new OrderItem(i.getProductId(), i.getSku(), i.getName(), i.getUnitPrice(), i.getQuantity()))
                .toList();
        return new Order(
                entity.getId(),
                entity.getBusinessKey(),
                entity.getOwnerUsername(),
                entity.getStatus(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getDeliveryAddress(),
                items,
                entity.getTotalAmount(),
                entity.getShippedBy(),
                entity.getDeliveredBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
