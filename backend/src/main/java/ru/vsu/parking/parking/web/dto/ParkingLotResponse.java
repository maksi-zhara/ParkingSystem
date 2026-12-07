package ru.vsu.parking.parking.web.dto;

import java.util.UUID;

public record ParkingLotResponse(
        UUID id,
        String code,
        String name,
        String address,
        boolean defaultLot,
        boolean active
) {
}
