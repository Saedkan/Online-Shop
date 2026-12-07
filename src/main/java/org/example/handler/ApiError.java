package org.example.handler;

public record ApiError(String code, String message, String correlationId) {
}
