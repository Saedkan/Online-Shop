package org.example.domain;

public class TransitionRule implements Rule {
    @Override
    public void check(OrderStatus from, OrderStatus to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Order status cannot be null");
        }

        boolean validTransition =
                (from == OrderStatus.CATALOG && to == OrderStatus.CART)
                        || (from == OrderStatus.CART && to == OrderStatus.PAID)
                        || (from == OrderStatus.PAID && to == OrderStatus.SHIPPED)
                        || (from == OrderStatus.SHIPPED && to == OrderStatus.DELIVERED);

        if (!validTransition) {
            throw new IllegalStateException(
                    "Invalid order status transition: " + from + " to " + to
            );
        }
    }
}
