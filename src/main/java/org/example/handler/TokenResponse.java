package org.example.handler;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
