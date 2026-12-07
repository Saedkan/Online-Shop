package org.example.handler;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.example.domain.Order;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
@Tag(name = "Cart")
@SecurityRequirement(name = "bearer")
public class CartController {

    public record AddCartItemRequest(
            @NotNull(message = "must not be null") UUID productId,
            @Min(value = 1, message = "must be >= 1") @Max(value = 99, message = "must be <= 99") Integer quantity
    ) {
    }

    public record UpdateCartQtyRequest(
            @Min(value = 0, message = "must be >= 0") @Max(value = 99, message = "must be <= 99") int quantity
    ) {
    }

    private final OrderService service;

    public CartController(OrderService service) {
        this.service = service;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get active CART order for signed-in USER")
    public Map<String, Object> activeCart(Authentication auth) {
        OrderResponse cart = service.getActiveCart(auth.getName())
                .map(OrderResponse::from)
                .orElse(null);
        java.util.HashMap<String, Object> body = new java.util.HashMap<>();
        body.put("cart", cart);
        return body;
    }

    @PostMapping(path = "/items", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Add product from catalog to CART (CATALOG -> CART)")
    public OrderResponse addItem(@Valid @RequestBody AddCartItemRequest req, Authentication auth) {
        int qty = req.quantity() == null ? 1 : req.quantity();
        Order order = service.addProductToCart(auth.getName(), req.productId(), qty);
        return OrderResponse.from(order);
    }

    @PatchMapping(path = "/items/{productId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update cart item quantity (0 removes item)")
    public Map<String, Object> updateItem(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateCartQtyRequest req,
            Authentication auth
    ) {
        OrderResponse cart = service.updateCartItemQuantity(auth.getName(), productId, req.quantity())
                .map(OrderResponse::from)
                .orElse(null);
        java.util.HashMap<String, Object> body = new java.util.HashMap<>();
        body.put("cart", cart);
        return body;
    }
}
