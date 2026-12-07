package ru.vsu.parking.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class JwtServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-05-24T12:00:00Z"),
            ZoneOffset.UTC
    );

    private final JwtService jwtService = new JwtService(
            new ObjectMapper(),
            "test-secret",
            60,
            FIXED_CLOCK
    );

    @Test
    void generateTokenAndParseTokenRoundTrip() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(
                userId,
                "teacher@vsu.ru",
                "password-hash",
                "Иванов Иван Иванович",
                true,
                List.of("TEACHER")
        );

        String token = jwtService.generateToken(principal);

        Optional<JwtUserClaims> claims = jwtService.parseToken(token);

        assertThat(claims).isPresent();
        assertThat(claims.get().userId()).isEqualTo(userId);
        assertThat(claims.get().email()).isEqualTo("teacher@vsu.ru");
        assertThat(claims.get().fullName()).isEqualTo("Иванов Иван Иванович");
        assertThat(claims.get().roles()).containsExactly("TEACHER");
    }

    @Test
    void parseTokenReturnsEmptyForTamperedToken() {
        UserPrincipal principal = new UserPrincipal(
                UUID.randomUUID(),
                "teacher@vsu.ru",
                "password-hash",
                "Иванов Иван Иванович",
                true,
                List.of("TEACHER")
        );

        String token = jwtService.generateToken(principal);
        String tamperedToken = token.substring(0, token.length() - 2) + "aa";

        Optional<JwtUserClaims> claims = jwtService.parseToken(tamperedToken);

        assertThat(claims).isEmpty();
    }
}
