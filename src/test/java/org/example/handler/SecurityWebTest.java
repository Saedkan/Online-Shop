package org.example.handler;

import org.example.persistence.UserEntity;
import org.example.persistence.UserJpaRepository;
import org.example.security.Roles;
import org.example.security.UserRegistrationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityWebTest {

    @Mock
    UserJpaRepository users;

    @Test
    void publicRegistrationAllowsOnlyUserRole() {
        UserRegistrationService reg = new UserRegistrationService(users, new BCryptPasswordEncoder());
        when(users.findByUsername("alice")).thenReturn(Optional.empty());
        when(users.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        RegisterResponse created = reg.registerCustomer(new RegisterRequest("alice", "secret123", null));
        assertEquals(Roles.USER, created.role());

        assertThrows(IllegalArgumentException.class,
                () -> reg.registerCustomer(new RegisterRequest("mallory", "secret123", Roles.MANAGER)));
    }

    @Test
    void staffCreationAllowsClerkAndManagerOnly() {
        UserRegistrationService reg = new UserRegistrationService(users, new BCryptPasswordEncoder());
        when(users.findByUsername("clerk1")).thenReturn(Optional.empty());
        when(users.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserRegistrationService.StaffUserSummary clerk = reg.createStaff("clerk1", "secret123", Roles.CLERK);
        assertEquals("clerk1", clerk.username());

        assertThrows(IllegalArgumentException.class,
                () -> reg.createStaff("bob", "secret123", Roles.USER));
    }
}
