package org.example.handler;

import org.example.domain.*;
import org.example.outbound.BudgetClient;
import org.example.persistence.OrderJpa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Plain unit test: no Spring, no database. The outbound port is a Mockito mock. */
class OrderServiceTest {

    private OrderJpa orders;
    private OrderNotifier notifier;
    private OrderService service;
    private BudgetClient budgetClient;

    @BeforeEach
    void setUp() {
        Rule rule = new RuleChain(
                List.of(
                        new TransitionRule(),
                        new ForbiddenRule()
                )
        );
        orders = mock(OrderJpa.class);
        notifier = mock(OrderNotifier.class);
        budgetClient = mock(BudgetClient.class);
        service = new OrderService(rule, orders, notifier, budgetClient);
    }

    @Nested
    class StatusTransitions {

        @Test
        void cartCanBecomePaid() {
            assertEquals(OrderStatus.PAID,
                    service.move(OrderStatus.CART, OrderStatus.PAID));
        }

        @Test
        void paidCanBecomeShipped() {
            assertEquals(OrderStatus.SHIPPED,
                    service.move(OrderStatus.PAID, OrderStatus.SHIPPED));
        }

        @Test
        void cartCannotBecomeDelivered() {
            assertThrows(IllegalStateException.class,
                    () -> service.move(OrderStatus.CART, OrderStatus.DELIVERED));
        }

        @Test
        void shippedCannotReturnToCart() {
            assertThrows(IllegalStateException.class,
                    () -> service.move(OrderStatus.SHIPPED, OrderStatus.CART));
        }

        @Test
        void deliveredCannotBecomeReturnedDirectly() {
            assertThrows(IllegalStateException.class,
                    () -> service.move(OrderStatus.DELIVERED, OrderStatus.RETURNED));
        }
    }

    @Nested
    class UpdateAndDelete {

        @Test
        void updateChangesTitleWhileInCart() {
            UUID id = UUID.randomUUID();
            when(orders.find(id)).thenReturn(java.util.Optional.of(
                    new Order(id, "ORD-19", OrderStatus.CART, "Laptop", "Notes")));
            when(orders.updateDetails(id, "Phone", "Notes")).thenReturn(
                    new Order(id, "ORD-19", OrderStatus.CART, "Phone", "Notes"));

            Order updated = service.update(id, "Phone", "Notes");

            assertEquals("Phone", updated.title());
            verify(orders).updateDetails(id, "Phone", "Notes");
        }

        @Test
        void updateRejectsPaidOrder() {
            UUID id = UUID.randomUUID();
            when(orders.find(id)).thenReturn(java.util.Optional.of(
                    new Order(id, "ORD-19", OrderStatus.PAID, "Laptop", "Notes")));

            assertThrows(IllegalStateException.class, () -> service.update(id, "Phone", "Notes"));
            verify(orders, never()).updateDetails(any(), any(), any());
        }

        @Test
        void deleteRemovesCartOrder() {
            UUID id = UUID.randomUUID();
            when(orders.find(id)).thenReturn(java.util.Optional.of(
                    new Order(id, "ORD-19", OrderStatus.CART, "Laptop", "Notes")));

            service.delete(id);

            verify(orders).delete(id);
        }

        @Test
        void deleteRejectsPaidOrder() {
            UUID id = UUID.randomUUID();
            when(orders.find(id)).thenReturn(java.util.Optional.of(
                    new Order(id, "ORD-19", OrderStatus.PAID, "Laptop", "Notes")));

            assertThrows(IllegalStateException.class, () -> service.delete(id));
            verify(orders, never()).delete(any());
        }
    }

    @Nested
    class Pay {

        @Test
        void cartBecomesPaidAndPersists() {
            UUID id = UUID.randomUUID();
            when(orders.find(id)).thenReturn(Optional.of(
                    new Order(id, "ORD-19", OrderStatus.CART, "Laptop", "Notes")));
            doNothing().when(budgetClient).checkBudget("ORD-19");
            doNothing().when(orders).updateStatus(id, OrderStatus.PAID);

            Order paid = service.pay(id, "manager");

            assertEquals(OrderStatus.PAID, paid.status());
            verify(orders).updateStatus(id, OrderStatus.PAID);
            verify(budgetClient).checkBudget("ORD-19");
        }

        @Test
        void forbiddenTransitionDoesNotUpdate() {
            UUID id = UUID.randomUUID();
            when(orders.find(id)).thenReturn(java.util.Optional.of(
                    new Order(id, "ORD-19", OrderStatus.SHIPPED, "Laptop", "Notes")));

            assertThrows(IllegalStateException.class, () -> service.pay(id, "manager"));
            verify(orders, never()).updateStatus(any(), any());
            verifyNoInteractions(budgetClient);
        }

        @Test
        void payFailsWith503WhenBudgetUnavailable() {
            UUID id = UUID.randomUUID();
            Order cart = new Order(id, "ORD-1", OrderStatus.CART, "Laptop", "desc");

            when(orders.find(id)).thenReturn(Optional.of(cart));
            doThrow(new DownstreamUnavailable("timeout")).when(budgetClient).checkBudget("ORD-1");

            assertThrows(DownstreamUnavailable.class, () -> service.pay(id, "manager"));

            verify(orders, never()).updateStatus(any(), any()); // Статус не изменился
        }

        @Test
        void payFailsWith422WhenBudgetRejected() {
            UUID id = UUID.randomUUID();
            Order cart = new Order(id, "ORD-1", OrderStatus.CART, "Laptop", "desc");

            when(orders.find(id)).thenReturn(Optional.of(cart));
            doThrow(new DownstreamRejected("400")).when(budgetClient).checkBudget("ORD-1");

            assertThrows(DownstreamRejected.class, () -> service.pay(id, "manager"));

            verify(orders, never()).updateStatus(any(), any());
        }
    }

    @Nested
    class Register {

        @Test
        void registerInsertsAndNotifiesThroughThePort() {
            UUID id = UUID.randomUUID();

            service.register(id, "ORD-19", "Laptop", "Notes");

            verify(orders).insert(id, "ORD-19", OrderStatus.CART, "Laptop", "Notes");
            verify(notifier).registered("ORD-19");
        }

        @Test
        void unavailableNotificationKeepsCartAndCallsOnce() {
            UUID id = UUID.randomUUID();
            doThrow(new DownstreamUnavailable("downstream 503"))
                    .when(notifier).registered("ORD-19");

            Order order = service.register(id, "ORD-19", "Laptop", "Notes");

            assertEquals(OrderStatus.CART, order.status());
            verify(orders).insert(id, "ORD-19", OrderStatus.CART, "Laptop", "Notes");
            verify(notifier, times(1)).registered("ORD-19");
        }

        @Test
        void rejectedNotificationKeepsCartAndCallsOnce() {
            UUID id = UUID.randomUUID();
            doThrow(new DownstreamRejected("downstream 400"))
                    .when(notifier).registered("ORD-19");

            Order order = service.register(id, "ORD-19", "Laptop", "Notes");

            assertEquals(OrderStatus.CART, order.status());
            verify(notifier, times(1)).registered("ORD-19");
        }

        @Test
        void duplicateDoesNotNotify() {
            UUID id = UUID.randomUUID();
            doThrow(new DuplicateOrder("ORD-19"))
                    .when(orders).insert(any(), any(), any(), any(), any());

            assertThrows(DuplicateOrder.class,
                    () -> service.register(id, "ORD-19", "Again", "Notes"));

            verify(notifier, never()).registered(any());
        }

        @Test
        void blankBusinessKeyIsRejectedBeforeAnyIo() {
            assertThrows(IllegalArgumentException.class,
                    () -> service.register(UUID.randomUUID(), "  ", "Laptop", "Notes"));

            verifyNoInteractions(orders, notifier);
        }
    }
}
