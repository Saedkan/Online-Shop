package org.example.domain;

import java.util.UUID;

public class ProductNotFound extends RuntimeException {
    public ProductNotFound(UUID id) {
        super("product not found: " + id);
    }
}
