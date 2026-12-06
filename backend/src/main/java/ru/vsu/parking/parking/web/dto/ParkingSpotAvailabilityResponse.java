package ru.vsu.parking.parking.web.dto;

import ru.vsu.parking.parking.domain.PlacementType;
import ru.vsu.parking.parking.domain.SpotType;

import java.math.BigDecimal;
import java.util.UUID;

public record ParkingSpotAvailabilityResponse(
        UUID id,
        String code,
        String zoneCode,
        SpotType spotType,
        PlacementType placementType,
        BigDecimal widthMeters,
        BigDecimal lengthMeters,
        BigDecimal x,
        BigDecimal y,
        BigDecimal displayWidth,
        BigDecimal displayHeight,
        BigDecimal rotationDeg,
        boolean active,
        ParkingSpotAvailabilityStatus availabilityStatus,
        String reason
) {
}
