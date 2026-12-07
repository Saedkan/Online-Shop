package org.example.handler;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @jakarta.validation.constraints.NotBlank(message = "must not be blank")
        @Size(min = 3, max = 64, message = "size must be between {min} and {max}")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "must contain only letters, digits, dot, underscore or dash")
        String username,

        @jakarta.validation.constraints.NotBlank(message = "must not be blank")
        @Size(min = 8, max = 128, message = "size must be between {min} and {max}")
        String password,

        String role
) {
    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + ", role=" + role + "]";
    }
}
