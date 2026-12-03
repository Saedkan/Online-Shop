package org.example.security;


import jakarta.annotation.PostConstruct;
import org.example.persistence.UserEntity;
import org.example.persistence.UserJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;


@Component
@Profile("dev")
public class BootstrapUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapUserSeeder.class);

    private final UserJpaRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.dev.clerk-password:}")
    private String clerkPassword;

    @Value("${app.dev.manager-password:}")
    private String managerPassword;

    public BootstrapUserSeeder(UserJpaRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seed("clerk", clerkPassword, "CLERK");
        seed("manager", managerPassword, "MANAGER");
    }

    private void seed(String username, String rawPassword, String role) {
        if (rawPassword == null || rawPassword.isBlank()) {
            log.warn("No password configured for user '{}'; skipping seeding", username);
            return;
        }

        if (users.findByUsername(username).isPresent()) {
            log.info("User '{}' already exists; skipping seeding", username);
            return;
        }

        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                username,
                encoder.encode(rawPassword),
                true,
                Set.of(role)
        );
        users.save(user);
        log.info("Seeder user '{}' with role '{}'", username, role);
    }

    @PostConstruct
    public void checkPasswords() {
        log.info("clerk-password is set: {}", clerkPassword != null && !clerkPassword.isBlank());
        log.info("manager-password is set: {}", managerPassword != null && !managerPassword.isBlank());
    }
}
