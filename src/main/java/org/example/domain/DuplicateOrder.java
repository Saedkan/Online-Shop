package org.example.domain;

public class DuplicateOrder extends RuntimeException {
    public DuplicateOrder(String businessKey) {
        super("order already exists: " + businessKey);
    }
}
