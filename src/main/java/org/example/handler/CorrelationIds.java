package org.example.handler;

import org.slf4j.MDC;

import java.util.UUID;

public final class CorrelationIds {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    private CorrelationIds() {
    }

    public static String current() {
        String id = MDC.get(MDC_KEY);
        return (id == null || id.isBlank()) ? "none" : id;
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }
}
