package org.example.domain;

public record OrderId(String value) {
    public OrderId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("businessKey must not be blank");
        }
        value = value.trim();
        if (value.length() > 64) {
            throw new IllegalArgumentException("businessKey length must be <= 64");
        }
    }
}
