package org.example.domain;

public class DuplicateSku extends RuntimeException {
    public DuplicateSku(String sku) {
        super("product already exists with sku: " + sku);
    }
}
