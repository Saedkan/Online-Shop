package org.example.handler;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}
