package org.example.persistence;

import org.example.domain.Order;
import org.example.domain.OrderStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderJpaRepositorySliceTest {

    @Test
    void mapsOrderEntityWithItemsAndAddressToDomain() {
        UUID orderId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        Instant now = Instant.now();

        OrderEntity entity = new OrderEntity(
                orderId, "ORD-2001", "alice", OrderStatus.CART,
                "Lamp (x1)", "Desk setup", "742 Evergreen Terrace",
                BigDecimal.valueOf(210), now, now
        );
        entity.getItems().add(new OrderItemEntity(
                UUID.randomUUID(), entity, productId, "LT-LMP-02", "Cantilever LED Task Lamp",
                BigDecimal.valueOf(210), 1
        ));

        Order domain = OrderMapper.toDomain(entity);
        assertEquals("ORD-2001", domain.businessKey());
        assertEquals("742 Evergreen Terrace", domain.deliveryAddress());
        assertEquals(1, domain.items().size());
        assertEquals("LT-LMP-02", domain.items().get(0).sku());
    }
}
