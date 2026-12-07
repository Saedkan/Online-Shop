package org.example.domain;

import java.util.UUID;

public class OrderNotFound extends RuntimeException {
    public OrderNotFound(UUID id) {
        super("order not found: " + id);
    }
}
