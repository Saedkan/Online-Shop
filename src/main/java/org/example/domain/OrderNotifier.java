package org.example.domain;

/**
 * Outbound port: one notification that an order was stored.
 * The adapter may throw {@link DownstreamUnavailable} or {@link DownstreamRejected}.
 */
public interface OrderNotifier {
    void registered(String businessKey);
}
