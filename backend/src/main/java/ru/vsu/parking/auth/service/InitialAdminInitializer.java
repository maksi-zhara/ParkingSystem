package ru.vsu.parking.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.config.properties.InitialAdminProperties;
import ru.vsu.parking.user.domain.Role;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.user.repository.RoleRepository;
import ru.vsu.parking.user.repository.UserRepository;

import java.time.OffsetDateTime;
import java.util.UUID;

@Slf4j
@Service
public class InitialAdminInitializer implements ApplicationRunner {

    private static final String PARKING_ADMIN_ROLE = "PARKING_ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final InitialAdminProperties initialAdminProperties;

    @Autowired
    public InitialAdminInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            InitialAdminProperties initialAdminProperties
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialAdminProperties = initialAdminProperties;
    }

    InitialAdminInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            boolean enabled,
            String email,
            String password,
            String fullName
    ) {
        this(
                userRepository,
                roleRepository,
                passwordEncoder,
                new InitialAdminProperties(enabled, email, password, fullName)
        );
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!initialAdminProperties.enabled()) {
            log.info("Initial parking admin creation skipped: disabled by configuration");
            return;
        }

        String email = initialAdminProperties.email();
        String password = initialAdminProperties.password();
        String fullName = initialAdminProperties.fullName();

        if (isBlank(email) || isBlank(password) || isBlank(fullName)) {
            throw new IllegalStateException("Initial parking admin configuration must include email, password and fullName");
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.info("Initial parking admin creation skipped: user already exists, email={}", email);
            return;
        }

        Role adminRole = roleRepository.findByCodeAndActiveTrue(PARKING_ADMIN_ROLE)
                .orElseThrow(() -> new IllegalStateException("Parking admin role not found"));

        OffsetDateTime now = OffsetDateTime.now();

        User admin = new User();
        admin.setId(UUID.randomUUID());
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setFullName(fullName);
        admin.setActive(true);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        admin.getRoles().add(adminRole);

        User savedAdmin = userRepository.save(admin);

        log.info("Initial parking admin created: userId={}, email={}", savedAdmin.getId(), savedAdmin.getEmail());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
