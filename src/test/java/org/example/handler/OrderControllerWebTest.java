package org.example.handler;

import org.example.domain.Order;
import org.example.domain.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrderControllerWebTest {

    @Mock
    OrderService service;

    @Test
    void payEndpointPassesDeliveryAddressAndReturnsPaidOrder() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new OrderController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        Order paid = new Order(
                id, "ORD-1001", "alice", OrderStatus.PAID,
                "Laptop (x1)", "Note", "221B Baker St", List.of(),
                BigDecimal.valueOf(1490), null, null, now, now
        );
        when(service.pay(eq(id), eq("alice"), eq("221B Baker St"))).thenReturn(paid);

        mvc.perform(post("/api/v1/orders/{id}/pay", id)
                        .principal(new TestingAuthenticationToken("alice", "pw", "ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliveryAddress\":\"221B Baker St\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.deliveryAddress").value("221B Baker St"));
    }

    @Test
    void listEndpointChecksStaffRole() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new OrderController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        when(service.listForActor("alice", false)).thenReturn(List.of());

        mvc.perform(get("/api/v1/orders")
                        .principal(new TestingAuthenticationToken("alice", "pw", "ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
