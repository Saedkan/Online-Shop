package org.example.domain;

/** Downstream timed out, refused the connection, or answered 429 / 5xx. Try later. */
public class DownstreamUnavailable extends RuntimeException {

    public DownstreamUnavailable(String message) {
        super(message);
    }
}
