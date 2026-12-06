package ru.vsu.parking.security;

import java.util.List;
import java.util.UUID;

public record JwtUserClaims(
        UUID userId,
        String email,
        String fullName,
        List<String> roles
) {
}
