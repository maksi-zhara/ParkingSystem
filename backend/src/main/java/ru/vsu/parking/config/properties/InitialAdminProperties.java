package ru.vsu.parking.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.initial-admin")
public record InitialAdminProperties(
        boolean enabled,
        String email,
        String password,
        String fullName
) {
}
