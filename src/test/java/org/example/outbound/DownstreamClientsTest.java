package org.example.outbound;

import com.sun.net.httpserver.HttpServer;
import org.example.domain.DownstreamRejected;
import org.example.domain.DownstreamUnavailable;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Real socket. No Spring context and no PostgreSQL.
 * The 200ms timeout exists only here. application-dev.yaml stays at 2s.
 */
class DownstreamClientsTest {

    @Test
    void slowSocketTimesOutAsUnavailable() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/notifications", exchange -> {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            HttpOrderNotifier notifier = notifier(server, Duration.ofMillis(200));
            assertThrows(DownstreamUnavailable.class, () -> notifier.registered("ORD-1"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void status503IsUnavailableAndIsPostedOnce() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = statusServer(503, calls);
        server.start();
        try {
            HttpOrderNotifier notifier = notifier(server, Duration.ofSeconds(2));
            assertThrows(DownstreamUnavailable.class, () -> notifier.registered("ORD-1"));
            assertThat(calls).hasValue(1);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void status400IsRejectedAndIsPostedOnce() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = statusServer(400, calls);
        server.start();
        try {
            HttpOrderNotifier notifier = notifier(server, Duration.ofSeconds(2));
            assertThrows(DownstreamRejected.class, () -> notifier.registered("ORD-1"));
            assertThat(calls).hasValue(1);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void outboundPostRepeatsCorrelationHeader() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        String[] seen = new String[1];
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/notifications", exchange -> {
            calls.incrementAndGet();
            seen[0] = exchange.getRequestHeaders().getFirst("X-Correlation-Id");
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        MDC.put("correlationId", "shop-4421");
        try {
            notifier(server, Duration.ofSeconds(2)).registered("ORD-1");
            assertThat(calls).hasValue(1);
            assertThat(seen[0]).isEqualTo("shop-4421");
        } finally {
            MDC.clear();
            server.stop(0);
        }
    }

    private static HttpOrderNotifier notifier(HttpServer server, Duration timeout) {
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        RestClient client = DownstreamClients.downstream(
                RestClient.builder(),
                new DownstreamProperties(baseUrl, timeout));
        return new HttpOrderNotifier(client);
    }

    private static HttpServer statusServer(int status, AtomicInteger calls) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/notifications", exchange -> {
            calls.incrementAndGet();
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        return server;
    }
}
