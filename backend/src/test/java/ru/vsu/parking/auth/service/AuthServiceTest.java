package ru.vsu.parking.auth.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.vsu.parking.auth.web.dto.AuthResponse;
import ru.vsu.parking.auth.web.dto.LoginRequest;
import ru.vsu.parking.auth.web.dto.RegisterRequest;
import ru.vsu.parking.security.JwtService;
import ru.vsu.parking.security.UserPrincipal;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AuthServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtService jwtService = mock(JwtService.class);
    private final AuthService service = new AuthService(
            userRepository,
            roleRepository,
            passwordEncoder,
            jwtService
    );

    @Test
    void registerCreatesUserWithPasswordHashAndRole() {
        Role teacherRole = createRole("TEACHER");

        when(userRepository.existsByEmailIgnoreCase("teacher@vsu.ru")).thenReturn(false);
        when(roleRepository.findByCodeAndActiveTrue("TEACHER")).thenReturn(Optional.of(teacherRole));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("jwt-token");

        RegisterRequest request = new RegisterRequest(
                "teacher@vsu.ru",
                "StrongPassword123",
                "Иванов Иван Иванович",
                "+7 (900) 000-00-00",
                "ФКН",
                "TEACHER"
        );

        AuthResponse response = service.register(request);

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("teacher@vsu.ru");
        assertThat(response.user().roles()).containsExactly("TEACHER");

        verify(userRepository).save(org.mockito.ArgumentMatchers.argThat(user ->
                user.getId() != null
                        && user.isActive()
                        && user.getCreatedAt() != null
                        && user.getUpdatedAt() != null
                        && !user.getPasswordHash().equals("StrongPassword123")
                        && passwordEncoder.matches("StrongPassword123", user.getPasswordHash())
                        && user.getRoles().contains(teacherRole)
        ));
    }

    @Test
    void registerThrowsWhenEmailAlreadyExists() {
        when(userRepository.existsByEmailIgnoreCase("teacher@vsu.ru")).thenReturn(true);

        RegisterRequest request = new RegisterRequest(
                "teacher@vsu.ru",
                "StrongPassword123",
                "Иванов Иван Иванович",
                null,
                null,
                "TEACHER"
        );

        assertThatThrownBy(() -> service.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void loginReturnsTokenWhenPasswordIsValid() {
        User user = createUser("teacher@vsu.ru", "StrongPassword123", createRole("TEACHER"));

        when(userRepository.findByEmailIgnoreCaseAndActiveTrue("teacher@vsu.ru")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("jwt-token");

        AuthResponse response = service.login(new LoginRequest("teacher@vsu.ru", "StrongPassword123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.user().id()).isEqualTo(user.getId());
        assertThat(response.user().email()).isEqualTo("teacher@vsu.ru");
        assertThat(response.user().roles()).containsExactly("TEACHER");
    }

    @Test
    void loginThrowsWhenPasswordIsInvalid() {
        User user = createUser("teacher@vsu.ru", "StrongPassword123", createRole("TEACHER"));

        when(userRepository.findByEmailIgnoreCaseAndActiveTrue("teacher@vsu.ru")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login(new LoginRequest("teacher@vsu.ru", "wrong-password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessageContaining("Invalid email or password");
    }

    private User createUser(String email, String password, Role role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName("Иванов Иван Иванович");
        user.setActive(true);
        user.setCreatedAt(OffsetDateTime.now().minusDays(1));
        user.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        user.getRoles().add(role);
        return user;
    }

    private Role createRole(String code) {
        Role role = new Role();
        role.setId(UUID.randomUUID());
        role.setCode(code);
        role.setName(code);
        role.setActive(true);
        role.setCreatedAt(OffsetDateTime.now().minusDays(1));
        role.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return role;
    }
}
