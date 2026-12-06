package ru.vsu.parking.vehicle.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record VehicleResponse(
        UUID id,
        String licensePlate,
        String brand,
        String model,
        BigDecimal widthMeters,
        BigDecimal lengthMeters,
        BigDecimal heightMeters,
        boolean active
) {
}
