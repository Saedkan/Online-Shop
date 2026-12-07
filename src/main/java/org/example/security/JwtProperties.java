package org.example.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "css.jwt")
public record JwtProperties(String secret, long ttlSeconds) {
    public JwtProperties {
        if (ttlSeconds <= 0) {
            ttlSeconds = 900;
        }
    }
}
