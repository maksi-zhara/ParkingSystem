package ru.vsu.parking.auth.service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.vsu.parking.user.domain.Role;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.user.repository.RoleRepository;
import ru.vsu.parking.user.repository.UserRepository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class InitialAdminInitializerTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final ApplicationArguments arguments = mock(ApplicationArguments.class);

    @Test
    void runCreatesInitialAdminWhenEnabledAndUserDoesNotExist() {
        Role adminRole = createRole();
        InitialAdminInitializer initializer = createInitializer(true);

        when(userRepository.existsByEmailIgnoreCase("admin@vsu.local")).thenReturn(false);
        when(roleRepository.findByCodeAndActiveTrue("PARKING_ADMIN")).thenReturn(Optional.of(adminRole));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        initializer.run(arguments);

        verify(userRepository).save(org.mockito.ArgumentMatchers.argThat(user ->
                user.getId() != null
                        && user.isActive()
                        && user.getEmail().equals("admin@vsu.local")
                        && user.getFullName().equals("Администратор парковки")
                        && user.getCreatedAt() != null
                        && user.getUpdatedAt() != null
                        && !user.getPasswordHash().equals("admin12345")
                        && passwordEncoder.matches("admin12345", user.getPasswordHash())
                        && user.getRoles().contains(adminRole)
        ));
    }

    @Test
    void runSkipsInitialAdminWhenDisabled() {
        InitialAdminInitializer initializer = createInitializer(false);

        initializer.run(arguments);

        verify(userRepository, never()).existsByEmailIgnoreCase(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void runSkipsInitialAdminWhenUserAlreadyExists() {
        InitialAdminInitializer initializer = createInitializer(true);

        when(userRepository.existsByEmailIgnoreCase("admin@vsu.local")).thenReturn(true);

        initializer.run(arguments);

        verify(roleRepository, never()).findByCodeAndActiveTrue(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void runThrowsWhenAdminRoleNotFound() {
        InitialAdminInitializer initializer = createInitializer(true);

        when(userRepository.existsByEmailIgnoreCase("admin@vsu.local")).thenReturn(false);
        when(roleRepository.findByCodeAndActiveTrue("PARKING_ADMIN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> initializer.run(arguments))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Parking admin role not found");
    }

    private InitialAdminInitializer createInitializer(boolean enabled) {
        return new InitialAdminInitializer(
                userRepository,
                roleRepository,
                passwordEncoder,
                enabled,
                "admin@vsu.local",
                "admin12345",
                "Администратор парковки"
        );
    }

    private Role createRole() {
        Role role = new Role();
        role.setId(UUID.randomUUID());
        role.setCode("PARKING_ADMIN");
        role.setName("Администратор парковки");
        role.setActive(true);
        role.setCreatedAt(OffsetDateTime.now().minusDays(1));
        role.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return role;
    }
}
