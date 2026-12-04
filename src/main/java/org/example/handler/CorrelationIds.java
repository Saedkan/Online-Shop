package org.example.handler;

import org.slf4j.MDC;

import java.util.UUID;

/**
 * The filter chooses the id. Advice and the security handlers only read it.
 * {@code missing} means the filter did not run. Nothing here mints a second id.
 */
public final class CorrelationIds {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    private CorrelationIds() {
    }

    public static String clean(String raw) {
        if (raw == null || raw.isBlank() || raw.length() > 64) {
            return UUID.randomUUID().toString();
        }
        if (raw.chars().anyMatch(Character::isWhitespace)) {
            return UUID.randomUUID().toString();
        }
        return raw;
    }

    public static String current() {
        String id = MDC.get(MDC_KEY);
        return id == null || id.isBlank() ? "missing" : id;
    }
}
