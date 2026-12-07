package ru.vsu.parking.user.web.dto;

import java.util.List;
import java.util.UUID;

public record AdminUserResponse(
        UUID id,
        String email,
        String fullName,
        List<String> roles,
        List<UUID> parkingLotIds
) {
}
