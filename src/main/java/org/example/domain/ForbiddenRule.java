package org.example.domain;

public class ForbiddenRule implements Rule {
    @Override
    public void check(OrderStatus from, OrderStatus to) {
        if (from == OrderStatus.RETURNED || to == OrderStatus.RETURNED) {
            throw new IllegalStateException("RETURNED orders cannot transition");
        }
    }
}
