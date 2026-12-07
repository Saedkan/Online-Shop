package org.example.security;

import org.example.domain.UsernameAlreadyExists;
import org.example.handler.RegisterRequest;
import org.example.handler.RegisterResponse;
import org.example.persistence.UserEntity;
import org.example.persistence.UserJpaRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class UserRegistrationService {

    public record StaffUserSummary(UUID id, String username, Set<String> roles, boolean enabled, Instant createdAt) {
    }

    private final UserJpaRepository users;
    private final PasswordEncoder encoder;

    public UserRegistrationService(UserJpaRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public RegisterResponse registerCustomer(RegisterRequest request) {
        if (request.role() != null && !request.role().isBlank() && !Roles.USER.equals(request.role())) {
            throw new IllegalArgumentException("public registration creates USER accounts only");
        }
        String username = request.username().trim();
        if (users.findByUsername(username).isPresent()) {
            throw new UsernameAlreadyExists(username);
        }
        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                username,
                encoder.encode(request.password()),
                true,
                Set.of(Roles.USER)
        );
        users.save(user);
        return new RegisterResponse(user.getId(), user.getUsername(), Roles.USER);
    }

    @Transactional(readOnly = true)
    public boolean hasAnyManager() {
        return users.existsByRolesContaining(Roles.MANAGER);
    }

    @Transactional
    public RegisterResponse bootstrapManager(String username, String password) {
        if (users.existsByRolesContaining(Roles.MANAGER)) {
            throw new IllegalStateException("initial manager has already been configured");
        }
        String cleanName = username.trim();
        if (users.findByUsername(cleanName).isPresent()) {
            throw new UsernameAlreadyExists(cleanName);
        }
        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                cleanName,
                encoder.encode(password),
                true,
                Set.of(Roles.MANAGER)
        );
        users.save(user);
        return new RegisterResponse(user.getId(), user.getUsername(), Roles.MANAGER);
    }

    @Transactional
    public StaffUserSummary createStaff(String username, String password, String role) {
        if (!Roles.CLERK.equals(role) && !Roles.MANAGER.equals(role)) {
            throw new IllegalArgumentException("role must be CLERK or MANAGER");
        }
        String cleanName = username.trim();
        if (users.findByUsername(cleanName).isPresent()) {
            throw new UsernameAlreadyExists(cleanName);
        }
        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                cleanName,
                encoder.encode(password),
                true,
                Set.of(role)
        );
        users.save(user);
        return new StaffUserSummary(user.getId(), user.getUsername(), user.getRoles(), user.isEnabled(), user.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<StaffUserSummary> listUsers() {
        return users.findAllByOrderByCreatedAtDesc().stream()
                .map(u -> new StaffUserSummary(u.getId(), u.getUsername(), u.getRoles(), u.isEnabled(), u.getCreatedAt()))
                .toList();
    }
}
