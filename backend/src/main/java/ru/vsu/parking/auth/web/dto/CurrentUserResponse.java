package ru.vsu.parking.auth.web.dto;

import java.util.List;
import java.util.UUID;

public record CurrentUserResponse(
        UUID id,
        String email,
        String fullName,
        List<String> roles
) {
}
