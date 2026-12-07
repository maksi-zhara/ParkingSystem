package ru.vsu.parking.parking.web.dto;

import ru.vsu.parking.parking.domain.LayoutElementType;

import java.math.BigDecimal;
import java.util.UUID;

public record ParkingLayoutElementResponse(
        UUID id,
        LayoutElementType elementType,
        String label,
        BigDecimal x,
        BigDecimal y,
        BigDecimal displayWidth,
        BigDecimal displayHeight,
        BigDecimal rotationDeg,
        int sortOrder,
        boolean active
) {
}
