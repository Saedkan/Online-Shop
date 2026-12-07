package org.example.handler;

import org.example.domain.ForbiddenAction;
import org.example.domain.Order;
import org.example.domain.OrderNotifier;
import org.example.domain.OrderStatus;
import org.example.domain.TransitionRule;
import org.example.outbound.BudgetClient;
import org.example.persistence.CatalogProductEntity;
import org.example.persistence.CatalogProductJpaRepository;
import org.example.persistence.OrderEntity;
import org.example.persistence.OrderItemEntity;
import org.example.persistence.OrderJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    OrderJpaRepository orders;
    @Mock
    CatalogProductJpaRepository products;
    @Mock
    OrderNotifier notifier;
    @Mock
    BudgetClient budgetClient;

    @Test
    void payRequiresDeliveryAddressAndTransitionsCartToPaid() {
        OrderService service = new OrderService(new TransitionRule(), orders, products, notifier, budgetClient);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        OrderEntity entity = new OrderEntity(
                id, "ORD-1001", "alice", OrderStatus.CART,
                "Laptop (x1)", "Work order", null, BigDecimal.valueOf(1490), now, now
        );
        entity.getItems().add(new OrderItemEntity(
                UUID.randomUUID(), entity, UUID.randomUUID(), "HW-LAP-14", "Laptop", BigDecimal.valueOf(1490), 1
        ));

        when(orders.findWithItemsById(id)).thenReturn(Optional.of(entity));
        when(orders.save(any(OrderEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(IllegalArgumentException.class, () -> service.pay(id, "alice", "  "));

        Order paid = service.pay(id, "alice", "221B Baker St");
        assertEquals(OrderStatus.PAID, paid.status());
        assertEquals("221B Baker St", paid.deliveryAddress());
        verify(budgetClient).checkBudget("ORD-1001");
    }

    @Test
    void shipAndDeliverFollowLifecycle() {
        OrderService service = new OrderService(new TransitionRule(), orders, products, notifier, budgetClient);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        OrderEntity entity = new OrderEntity(
                id, "ORD-1002", "alice", OrderStatus.PAID,
                "Keyboard (x1)", "Desc", "12 Main St", BigDecimal.valueOf(185), now, now
        );

        when(orders.findWithItemsById(id)).thenReturn(Optional.of(entity));
        when(orders.save(any(OrderEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Order shipped = service.ship(id, "clerk1");
        assertEquals(OrderStatus.SHIPPED, shipped.status());
        assertEquals("clerk1", shipped.shippedBy());

        Order delivered = service.deliver(id, "manager1");
        assertEquals(OrderStatus.DELIVERED, delivered.status());
        assertEquals("manager1", delivered.deliveredBy());
    }

    @Test
    void nonOwnerCannotPayOthersOrder() {
        OrderService service = new OrderService(new TransitionRule(), orders, products, notifier, budgetClient);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        OrderEntity entity = new OrderEntity(
                id, "ORD-1003", "alice", OrderStatus.CART,
                "Lamp", "Desc", "12 Main St", BigDecimal.valueOf(210), now, now
        );
        when(orders.findWithItemsById(id)).thenReturn(Optional.of(entity));

        assertThrows(ForbiddenAction.class, () -> service.pay(id, "bob", "99 Oak Ave"));
    }

    @Test
    void addProductToCartCreatesCartOrder() {
        OrderService service = new OrderService(new TransitionRule(), orders, products, notifier, budgetClient);
        UUID productId = UUID.randomUUID();
        CatalogProductEntity product = new CatalogProductEntity(
                productId, "HW-KBD-65", "Keyboard", "Peripherals",
                BigDecimal.valueOf(185), "Mechanical", "", true, Instant.now()
        );
        when(products.findById(productId)).thenReturn(Optional.of(product));
        when(orders.findFirstByOwnerUsernameAndStatus("alice", OrderStatus.CART)).thenReturn(Optional.empty());
        when(orders.existsByBusinessKey(any())).thenReturn(false);
        when(orders.save(any(OrderEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Order cart = service.addProductToCart("alice", productId, 2);
        assertEquals(OrderStatus.CART, cart.status());
        assertEquals(BigDecimal.valueOf(370), cart.totalAmount());
    }
}
