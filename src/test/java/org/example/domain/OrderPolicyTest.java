package org.example.domain;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderPolicyTest {

    @Test
    void enforcesRolePerLifecycleStage() {
        assertTrue(OrderPolicy.canTransition(OrderStatus.CATALOG, OrderStatus.CART, Set.of("USER")));
        assertTrue(OrderPolicy.canTransition(OrderStatus.CART, OrderStatus.PAID, Set.of("USER")));
        assertFalse(OrderPolicy.canTransition(OrderStatus.CART, OrderStatus.PAID, Set.of("MANAGER")));

        assertTrue(OrderPolicy.canTransition(OrderStatus.PAID, OrderStatus.SHIPPED, Set.of("CLERK")));
        assertFalse(OrderPolicy.canTransition(OrderStatus.PAID, OrderStatus.SHIPPED, Set.of("USER")));

        assertTrue(OrderPolicy.canTransition(OrderStatus.SHIPPED, OrderStatus.DELIVERED, Set.of("MANAGER")));
        assertFalse(OrderPolicy.canTransition(OrderStatus.SHIPPED, OrderStatus.DELIVERED, Set.of("CLERK")));
    }
}
