package ru.vsu.parking.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.auth.web.dto.AuthResponse;
import ru.vsu.parking.auth.web.dto.CurrentUserResponse;
import ru.vsu.parking.auth.web.dto.LoginRequest;
import ru.vsu.parking.auth.web.dto.RegisterRequest;
import ru.vsu.parking.security.JwtService;
import ru.vsu.parking.security.UserPrincipal;
import ru.vsu.parking.user.domain.Role;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.user.repository.RoleRepository;
import ru.vsu.parking.user.repository.UserRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim();
        String fullName = request.fullName().trim().replaceAll("\\s+", " ");
        String phone = trimToNull(request.phone());
        String department = trimToNull(request.department());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("User with this email already exists");
        }

        Role role = roleRepository.findByCodeAndActiveTrue(request.roleCode())
                .orElseThrow(() -> new IllegalArgumentException("Role not found: " + request.roleCode()));

        OffsetDateTime now = OffsetDateTime.now();

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setDepartment(department);
        user.setActive(true);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        user.getRoles().add(role);

        User savedUser = userRepository.save(user);
        UserPrincipal principal = UserPrincipal.from(savedUser);
        String accessToken = jwtService.generateToken(principal);

        log.info(
                "User registered: userId={}, email={}, roles={}",
                savedUser.getId(),
                savedUser.getEmail(),
                principal.getRoleCodes()
        );

        return new AuthResponse(accessToken, TOKEN_TYPE, toCurrentUserResponse(principal));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCaseAndActiveTrue(request.email())
                .orElseThrow(() -> {
                    log.warn("Login failed: email={}, reason=user_not_found", request.email());
                    return new BadCredentialsException("Invalid email or password");
                });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Login failed: email={}, reason=invalid_password", request.email());
            throw new BadCredentialsException("Invalid email or password");
        }

        UserPrincipal principal = UserPrincipal.from(user);
        String accessToken = jwtService.generateToken(principal);

        log.info("User logged in: userId={}, email={}", user.getId(), user.getEmail());

        return new AuthResponse(accessToken, TOKEN_TYPE, toCurrentUserResponse(principal));
    }

    public CurrentUserResponse getCurrentUser(UserPrincipal principal) {
        return toCurrentUserResponse(principal);
    }

    private CurrentUserResponse toCurrentUserResponse(UserPrincipal principal) {
        return new CurrentUserResponse(
                principal.getId(),
                principal.getEmail(),
                principal.getFullName(),
                principal.getRoleCodes()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
