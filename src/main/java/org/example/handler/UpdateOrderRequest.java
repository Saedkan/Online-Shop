package org.example.handler;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateOrderRequest(
        @NotBlank(message = "must not be blank")
        @Size(max = 120, message = "size must be between {min} and {max}") String title,
        @NotBlank(message = "must not be blank")
        @Size(max = 500, message = "size must be between {min} and {max}") String description,
        @Size(max = 300, message = "size must be between {min} and {max}") String deliveryAddress
) {
}
