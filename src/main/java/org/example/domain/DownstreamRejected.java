package org.example.domain;

/** Downstream answered with a 4xx other than 429. The request we sent was rejected. */
public class DownstreamRejected extends RuntimeException {

    public DownstreamRejected(String message) {
        super(message);
    }
}
