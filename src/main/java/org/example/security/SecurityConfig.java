package org.example.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.handler.CorrelationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@Import(CorrelationFilter.class)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain apiSecurity(HttpSecurity http, ObjectMapper objectMapper,
                                           CorrelationFilter correlationFilter) throws Exception {
        ApiSecurityErrors errors = new ApiSecurityErrors(objectMapper);

        http
                .addFilterBefore(correlationFilter, BearerTokenAuthenticationFilter.class)
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/bootstrap-status").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/bootstrap-manager").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/catalog").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/src/assets/images/**", "/favicon.ico")
                        .permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/me")
                        .hasAnyRole(Roles.USER, Roles.CLERK, Roles.MANAGER)
                        .requestMatchers(HttpMethod.POST, "/api/v1/catalog").hasRole(Roles.MANAGER)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/catalog/{id}").hasRole(Roles.MANAGER)
                        .requestMatchers("/api/v1/cart", "/api/v1/cart/**").hasRole(Roles.USER)
                        .requestMatchers(HttpMethod.POST, "/api/v1/orders/{id}/pay").hasRole(Roles.USER)
                        .requestMatchers(HttpMethod.POST, "/api/v1/orders/{id}/ship").hasRole(Roles.CLERK)
                        .requestMatchers(HttpMethod.POST, "/api/v1/orders/{id}/deliver").hasRole(Roles.MANAGER)
                        .requestMatchers(HttpMethod.GET, "/api/v1/orders", "/api/v1/orders/{id}")
                        .hasAnyRole(Roles.USER, Roles.CLERK, Roles.MANAGER)
                        .requestMatchers(HttpMethod.POST, "/api/v1/orders").hasRole(Roles.USER)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/orders/{id}").hasRole(Roles.USER)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/orders/{id}").hasRole(Roles.USER)
                        .requestMatchers("/api/v1/admin/**").hasRole(Roles.MANAGER)
                        .anyRequest().denyAll()
                );
        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<String> roles = jwt.getClaimAsStringList("roles");
            if (roles == null || roles.isEmpty()) {
                return List.of();
            }
            return roles.stream()
                    .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                    .map(SimpleGrantedAuthority::new)
                    .map(GrantedAuthority.class::cast)
                    .toList();
        });
        return converter;
    }
}
