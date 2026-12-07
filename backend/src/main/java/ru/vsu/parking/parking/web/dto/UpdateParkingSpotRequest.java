package ru.vsu.parking.parking.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import ru.vsu.parking.parking.domain.PlacementType;
import ru.vsu.parking.parking.domain.SpotType;

import java.math.BigDecimal;

public record UpdateParkingSpotRequest(
        @Size(max = 64)
        String code,

        @Size(max = 64)
        String zoneCode,

        SpotType spotType,

        PlacementType placementType,

        @DecimalMin(value = "0.001")
        BigDecimal widthMeters,

        @DecimalMin(value = "0.001")
        BigDecimal lengthMeters,

        BigDecimal x,

        BigDecimal y,

        @DecimalMin(value = "0.001")
        BigDecimal displayWidth,

        @DecimalMin(value = "0.001")
        BigDecimal displayHeight,

        BigDecimal rotationDeg,

        Boolean active
) {
}
