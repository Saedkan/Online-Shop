package org.example.security;

import org.example.domain.UsernameAlreadyExists;
import org.example.handler.RegisterRequest;
import org.example.handler.RegisterResponse;
import org.example.persistence.UserEntity;
import org.example.persistence.UserJpaRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class UserRegistrationService {

    private final UserJpaRepository users;
    private final PasswordEncoder encoder;

    private static final String DEFAULT_ROLE = "CLERK";

    public UserRegistrationService(UserJpaRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (users.findByUsername(request.username()).isPresent()) {
            throw new UsernameAlreadyExists(request.username());
        }

        String role = request.role() == null || request.role().isBlank() ? DEFAULT_ROLE : request.role();

        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                request.username(),
                encoder.encode(request.password()),
                true,
                Set.of(role)
        );

        users.save(user);

        return new RegisterResponse(user.getId(), user.getUsername(), role);
    }
}
