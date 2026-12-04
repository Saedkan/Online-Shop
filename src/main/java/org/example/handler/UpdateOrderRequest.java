package org.example.handler;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /api/v1/orders/{id}. Title and description are mutable while CART.
 * Business key and status stay put.
 */
public record UpdateOrderRequest(
        @NotBlank(message = "must not be blank")
        @Size(max = 120, message = "size must be between {min} and {max}") String title,
        @NotBlank(message = "must not be blank")
        @Size(max = 500, message = "size must be between {min} and {max}") String description
) {
}
