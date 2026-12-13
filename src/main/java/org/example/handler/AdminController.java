package org.example.handler;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.example.security.UserRegistrationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin")
@SecurityRequirement(name = "bearer")
public class AdminController {

    public record CreateStaffRequest(
            @NotBlank(message = "must not be blank")
            @Size(min = 3, max = 64, message = "size must be between {min} and {max}")
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "must contain only letters, digits, dot, underscore or dash")
            String username,

            @NotBlank(message = "must not be blank")
            @Size(min = 8, max = 128, message = "size must be between {min} and {max}")
            String password,

            @NotBlank(message = "must not be blank")
            @Pattern(regexp = "CLERK|MANAGER", message = "must be CLERK or MANAGER")
            String role
    ) {
    }

    private final UserRegistrationService users;

    public AdminController(UserRegistrationService users) {
        this.users = users;
    }

    @GetMapping(path = "/users", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "List all user accounts (MANAGER only)")
    public List<UserRegistrationService.StaffUserSummary> listUsers() {
        return users.listUsers();
    }

    @PostMapping(path = "/users", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create a CLERK or MANAGER staff account (MANAGER only)")
    public ResponseEntity<UserRegistrationService.StaffUserSummary> createStaff(
            @Valid @RequestBody CreateStaffRequest request
    ) {
        return ResponseEntity.status(201).body(
                users.createStaff(request.username(), request.password(), request.role())
        );
    }
}
