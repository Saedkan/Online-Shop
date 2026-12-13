package org.example.handler;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.example.security.TokenService;
import org.example.security.UserRegistrationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth")
public class AuthController {

    private static final String TOKEN_TYPE = "Bearer";

    public record BootstrapManagerRequest(
            @NotBlank(message = "must not be blank")
            @Size(min = 3, max = 64, message = "size must be between {min} and {max}")
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "must contain only letters, digits, dot, underscore or dash")
            String username,
            @NotBlank(message = "must not be blank")
            @Size(min = 8, max = 128, message = "size must be between {min} and {max}")
            String password
    ) {
    }

    private final AuthenticationManager authenticationManager;
    private final TokenService tokens;
    private final UserRegistrationService userRegistrationService;

    public AuthController(
            AuthenticationManager authenticationManager,
            TokenService tokens,
            UserRegistrationService userRegistrationService
    ) {
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
        this.userRegistrationService = userRegistrationService;
    }

    @PostMapping(path = "/login", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Log in and receive a 15 minute JWT")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username().trim(), request.password()));
        TokenService.IssuedToken token = tokens.issue(authentication);
        return new LoginResponse(token.value(), TOKEN_TYPE, token.expiresInSeconds());
    }

    @PostMapping(path = "/register", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Register a new customer account (USER role only)")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = userRegistrationService.registerCustomer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping(path = "/bootstrap-status", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Boolean> bootstrapStatus() {
        return Map.of("needsInitialManager", !userRegistrationService.hasAnyManager());
    }

    @PostMapping(path = "/bootstrap-manager", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RegisterResponse> bootstrapManager(@Valid @RequestBody BootstrapManagerRequest request) {
        RegisterResponse response = userRegistrationService.bootstrapManager(request.username(), request.password());
        return ResponseEntity.status(201).body(response);
    }
}
