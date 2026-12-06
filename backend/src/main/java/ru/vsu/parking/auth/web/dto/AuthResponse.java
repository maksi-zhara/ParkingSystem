package ru.vsu.parking.auth.web.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        CurrentUserResponse user
) {
}
