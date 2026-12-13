package org.example.domain;

import java.util.Set;

public final class OrderPolicy {

    private OrderPolicy() {
    }

    public static boolean canTransition(OrderStatus from, OrderStatus to, Set<String> roles) {
        if (from == null || to == null || roles == null) {
            return false;
        }
        if (from == OrderStatus.CATALOG && to == OrderStatus.CART) {
            return roles.contains("USER");
        }
        if (from == OrderStatus.CART && to == OrderStatus.PAID) {
            return roles.contains("USER");
        }
        if (from == OrderStatus.PAID && to == OrderStatus.SHIPPED) {
            return roles.contains("CLERK");
        }
        if (from == OrderStatus.SHIPPED && to == OrderStatus.DELIVERED) {
            return roles.contains("MANAGER");
        }
        return false;
    }
}
