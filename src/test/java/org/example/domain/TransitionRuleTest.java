package org.example.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransitionRuleTest {

    private final TransitionRule rule = new TransitionRule();

    @Test
    void allowsValidFiveStageLifecycleTransitions() {
        assertDoesNotThrow(() -> rule.check(OrderStatus.CATALOG, OrderStatus.CART));
        assertDoesNotThrow(() -> rule.check(OrderStatus.CART, OrderStatus.PAID));
        assertDoesNotThrow(() -> rule.check(OrderStatus.PAID, OrderStatus.SHIPPED));
        assertDoesNotThrow(() -> rule.check(OrderStatus.SHIPPED, OrderStatus.DELIVERED));
    }

    @Test
    void rejectsSkippedOrBackwardTransitions() {
        assertThrows(IllegalStateException.class, () -> rule.check(OrderStatus.CART, OrderStatus.SHIPPED));
        assertThrows(IllegalStateException.class, () -> rule.check(OrderStatus.PAID, OrderStatus.DELIVERED));
        assertThrows(IllegalStateException.class, () -> rule.check(OrderStatus.DELIVERED, OrderStatus.CART));
    }
}
