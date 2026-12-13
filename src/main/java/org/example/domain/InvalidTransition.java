package org.example.domain;

public class InvalidTransition extends IllegalStateException {
    public InvalidTransition(OrderStatus from, OrderStatus to) {
        super("Invalid order status transition: " + from + " to " + to);
    }
}
