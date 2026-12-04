package org.example.handler;

import com.jayway.jsonpath.JsonPath;
import org.example.domain.DuplicateOrder;
import org.example.domain.Order;
import org.example.domain.OrderNotFound;
import org.example.domain.OrderStatus;
import org.example.security.ApiAccessDeniedHandler;
import org.example.security.ApiAuthenticationEntryPoint;
import org.example.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice: HTTP contract only. The service is mocked; PostgreSQL does not start.
 * Lab 4 statuses still hold — calls that need a role now send a JWT.
 */
@WebMvcTest(controllers = OrderController.class)
@Import({
        OrderController.class,
        ApiExceptionHandler.class,
        SecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class
})
class OrderControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService service;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        when(service.register(any(UUID.class), eq("ORD-1"), eq("Laptop"), eq("Notes")))
                .thenAnswer(invocation -> new Order(
                        invocation.getArgument(0),
                        "ORD-1",
                        OrderStatus.CART,
                        "Laptop",
                        "Notes"));

        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"businessKey":"ORD-1","title":"Laptop","description":"Notes"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.businessKey").value("ORD-1"))
                .andExpect(jsonPath("$.status").value("CART"))
                .andExpect(jsonPath("$.title").value("Laptop"))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();

        String id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        assertThat(result.getResponse().getHeader("Location")).endsWith("/api/v1/orders/" + id);
    }

    @Test
    void blankTitleIs400AndDoesNotCallService() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"businessKey":"ORD-1","title":"","description":"Notes"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"))
                .andExpect(jsonPath("$.message").value(containsString("title")));

        verify(service, never()).register(any(), any(), any(), any());
    }

    @Test
    void missingOrderIs404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.get(id)).thenThrow(new OrderNotFound(id));

        mockMvc.perform(get("/api/v1/orders/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void duplicateIs409() throws Exception {
        when(service.register(any(UUID.class), eq("ORD-1"), eq("Again"), eq("Notes")))
                .thenThrow(new DuplicateOrder("ORD-1"));

        mockMvc.perform(post("/api/v1/orders")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"businessKey":"ORD-1","title":"Again","description":"Notes"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE"));
    }

    @Test
    void businessKeyInPathIs400() throws Exception {
        mockMvc.perform(get("/api/v1/orders/{id}", "ORD-1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"))
                .andExpect(jsonPath("$.message").value(containsString("id must be a UUID")));
    }

    @Test
    void correlationHeaderIsEchoedOn400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(ApiExceptionHandler.CORRELATION_HEADER, "caller-corr-42")
                        .content("""
                                {"businessKey":"","title":"Laptop","description":"Notes"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(header().string(ApiExceptionHandler.CORRELATION_HEADER, "caller-corr-42"))
                .andExpect(jsonPath("$.code").value("VALIDATION"))
                .andExpect(jsonPath("$.correlationId").value("caller-corr-42"));
    }

    @Test
    void updateReturns200WithNewTitle() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.update(id, "Phone", "Notes"))
                .thenReturn(new Order(id, "ORD-1", OrderStatus.CART, "Phone", "Notes"));

        mockMvc.perform(put("/api/v1/orders/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Phone","description":"Notes"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.title").value("Phone"))
                .andExpect(jsonPath("$.status").value("CART"));
    }

    @Test
    void updateBlankTitleIs400AndDoesNotCallService() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/api/v1/orders/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","description":"Notes"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"));

        verify(service, never()).update(any(), any(), any());
    }

    @Test
    void updatePaidOrderIs409() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.update(id, "Phone", "Notes"))
                .thenThrow(new IllegalStateException("only CART orders can be updated; current status is PAID"));

        mockMvc.perform(put("/api/v1/orders/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Phone","description":"Notes"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void deleteReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/orders/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK"))))
                .andExpect(status().isNoContent());

        verify(service).delete(id);
    }

    @Test
    void deleteMissingIs404() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new OrderNotFound(id)).when(service).delete(id);

        mockMvc.perform(delete("/api/v1/orders/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLERK"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
