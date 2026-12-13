package org.example.security;

import org.example.persistence.UserEntity;
import org.example.persistence.UserJpaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Component
public class BootstrapDevUsersRunner implements ApplicationRunner {

    private final UserJpaRepository users;
    private final PasswordEncoder encoder;
    private final String clerkPassword;
    private final String managerPassword;

    public BootstrapDevUsersRunner(
            UserJpaRepository users,
            PasswordEncoder encoder,
            @Value("${DEV_CLERK_PASSWORD:}") String clerkPassword,
            @Value("${DEV_MANAGER_PASSWORD:}") String managerPassword
    ) {
        this.users = users;
        this.encoder = encoder;
        this.clerkPassword = clerkPassword;
        this.managerPassword = managerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (clerkPassword != null && !clerkPassword.isBlank() && users.findByUsername("clerk").isEmpty()) {
            users.save(new UserEntity(UUID.randomUUID(), "clerk", encoder.encode(clerkPassword), true, Set.of(Roles.CLERK)));
        }
        if (managerPassword != null && !managerPassword.isBlank() && users.findByUsername("manager").isEmpty()) {
            users.save(new UserEntity(UUID.randomUUID(), "manager", encoder.encode(managerPassword), true, Set.of(Roles.MANAGER)));
        }
    }
}
