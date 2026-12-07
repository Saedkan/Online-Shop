package org.example.handler;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.domain.Order;
import org.example.security.Roles;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders")
@SecurityRequirement(name = "bearer")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "List orders (USER sees own orders; CLERK & MANAGER see all)")
    public List<OrderResponse> list(Authentication authentication) {
        return service.listForActor(authentication.getName(), isStaff(authentication)).stream()
                .map(OrderResponse::from)
                .toList();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create one order (USER)")
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication
    ) {
        UUID id = UUID.randomUUID();
        Order order = service.register(
                id,
                request.businessKey(),
                authentication.getName(),
                request.title(),
                request.description()
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
        return ResponseEntity.created(location).body(OrderResponse.from(order));
    }

    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Read one order by UUID")
    public OrderResponse get(@PathVariable UUID id, Authentication authentication) {
        return OrderResponse.from(service.getForActor(id, authentication.getName(), isStaff(authentication)));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update order title, description, and deliveryAddress (USER, CART only)")
    public OrderResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrderRequest request,
            Authentication authentication
    ) {
        return OrderResponse.from(service.updateDetails(
                id,
                authentication.getName(),
                request.title(),
                request.description(),
                request.deliveryAddress()
        ));
    }

    @DeleteMapping(path = "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete one order (USER, CART only)")
    public void delete(@PathVariable UUID id, Authentication authentication) {
        service.delete(id, authentication.getName());
    }

    @PostMapping(path = "/{id}/pay", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Pay an order (CART -> PAID, requires deliveryAddress). USER only.")
    public OrderResponse pay(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) PayOrderRequest request,
            Authentication authentication
    ) {
        String address = request == null ? null : request.deliveryAddress();
        return OrderResponse.from(service.pay(id, authentication.getName(), address));
    }

    @PostMapping(path = "/{id}/ship", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Verify and ship an order (PAID -> SHIPPED). CLERK only.")
    public OrderResponse ship(@PathVariable UUID id, Authentication authentication) {
        return OrderResponse.from(service.ship(id, authentication.getName()));
    }

    @PostMapping(path = "/{id}/deliver", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Complete order delivery (SHIPPED -> DELIVERED). MANAGER only.")
    public OrderResponse deliver(@PathVariable UUID id, Authentication authentication) {
        return OrderResponse.from(service.deliver(id, authentication.getName()));
    }

    private static boolean isStaff(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + Roles.CLERK).equals(a.getAuthority())
                        || ("ROLE_" + Roles.MANAGER).equals(a.getAuthority()));
    }
}
