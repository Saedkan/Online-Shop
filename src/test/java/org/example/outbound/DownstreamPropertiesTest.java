package org.example.outbound;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DownstreamPropertiesTest {

    @Test
    void providesDefaultTimeoutsWhenNull() {
        DownstreamProperties props = new DownstreamProperties("", null, null);
        assertEquals(Duration.ofSeconds(2), props.connectTimeout());
        assertEquals(Duration.ofSeconds(3), props.readTimeout());
    }
}
