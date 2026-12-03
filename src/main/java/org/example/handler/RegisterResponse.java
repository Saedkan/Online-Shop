package org.example.handler;

import java.util.UUID;

public record RegisterResponse(UUID id, String username, String role) {
}
