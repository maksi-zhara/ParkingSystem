package ru.vsu.parking.parking.web.dto;

import ru.vsu.parking.parking.domain.LevelType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ParkingLevelResponse(
        UUID id,
        String code,
        String name,
        LevelType levelType,
        int sortOrder,
        BigDecimal schemeWidth,
        BigDecimal schemeHeight,
        String backgroundImageUrl,
        boolean active,
        List<ParkingSpotResponse> spots,
        List<ParkingLayoutElementResponse> elements
) {
}
