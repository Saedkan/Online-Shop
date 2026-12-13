package org.example.outbound;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "css.downstream")
public record DownstreamProperties(
        String baseUrl,
        Duration connectTimeout,
        Duration readTimeout
) {
    public DownstreamProperties {
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(2);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(3);
        }
    }
}
