package org.example.outbound;

import org.example.domain.DownstreamRejected;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class DownstreamClientsTest {

    @Test
    void notifierIsNoOpWhenBaseUrlIsBlank() {
        DownstreamProperties props = new DownstreamProperties("", Duration.ofSeconds(1), Duration.ofSeconds(1));
        RestClient client = DownstreamClients.downstream(RestClient.builder(), props);
        HttpOrderNotifier notifier = new HttpOrderNotifier(client, props);
        assertDoesNotThrow(() -> notifier.registered("ORD-1001"));
    }

    @Test
    void mapsNon2xxToDownstreamRejected() {
        assertInstanceOf(DownstreamRejected.class, DownstreamClients.map(422));
    }
}
