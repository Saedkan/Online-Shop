package org.example.handler;

import jakarta.validation.constraints.Size;

public record PayOrderRequest(
        @Size(max = 300, message = "size must be between {min} and {max}") String deliveryAddress
) {
}
