package ru.vsu.parking.parking.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.vsu.parking.parking.domain.PlacementType;
import ru.vsu.parking.parking.domain.SpotType;

import java.math.BigDecimal;

public record CreateParkingSpotRequest(
        @NotBlank
        @Size(max = 64)
        String code,

        @Size(max = 64)
        String zoneCode,

        @NotNull
        SpotType spotType,

        @NotNull
        PlacementType placementType,

        @NotNull
        @DecimalMin(value = "0.001")
        BigDecimal widthMeters,

        @NotNull
        @DecimalMin(value = "0.001")
        BigDecimal lengthMeters,

        @NotNull
        BigDecimal x,

        @NotNull
        BigDecimal y,

        @NotNull
        @DecimalMin(value = "0.001")
        BigDecimal displayWidth,

        @NotNull
        @DecimalMin(value = "0.001")
        BigDecimal displayHeight,

        @NotNull
        BigDecimal rotationDeg,

        Boolean active

) {
}
