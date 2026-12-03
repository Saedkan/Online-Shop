package org.example.handler;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/v1/auth/register. Role is always CLERK. */
public record RegisterRequest(
        @NotBlank(message = "must not be blank")
        @Size(min = 3, max = 64, message = "size must be between {min} and {max}")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "must contain only letters, digits, dot, underscore or dash")
        String username,

        @NotBlank(message = "must not be blank")
        @Size(min = 8, max = 128, message = "size must be between {min} and {max}")
        String password
) {
    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + "]";
    }
}