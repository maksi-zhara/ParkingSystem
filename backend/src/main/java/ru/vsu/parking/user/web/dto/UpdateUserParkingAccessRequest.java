package ru.vsu.parking.user.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record UpdateUserParkingAccessRequest(
        @NotNull
        List<@NotNull UUID> parkingLotIds
) {
}
