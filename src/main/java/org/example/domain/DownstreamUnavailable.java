package org.example.domain;

public class DownstreamUnavailable extends RuntimeException {
    public DownstreamUnavailable(String message) {
        super(message);
    }
}
