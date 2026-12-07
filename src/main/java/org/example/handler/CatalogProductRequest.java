package org.example.handler;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CatalogProductRequest(
        @NotBlank(message = "must not be blank")
        @Size(max = 32, message = "size must be between {min} and {max}")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "must contain only letters, digits, dot, underscore or dash")
        String sku,

        @NotBlank(message = "must not be blank")
        @Size(max = 100, message = "size must be between {min} and {max}")
        String name,

        @NotBlank(message = "must not be blank")
        @Size(max = 48, message = "size must be between {min} and {max}")
        String category,

        @NotNull(message = "must not be null")
        @DecimalMin(value = "0.01", message = "must be greater than 0")
        @DecimalMax(value = "1000000.00", message = "must be <= 1000000")
        BigDecimal price,

        @NotBlank(message = "must not be blank")
        @Size(max = 500, message = "size must be between {min} and {max}")
        String description,

        @Size(max = 500, message = "size must be between {min} and {max}")
        String imageUrl,

        Boolean inStock
) {
}
