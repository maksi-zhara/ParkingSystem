package ru.vsu.parking.vehicle.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.vsu.parking.common.validation.RussianLicensePlate;

import java.math.BigDecimal;

public record CreateVehicleRequest(
        @NotBlank
        @Size(max = 32)
        @RussianLicensePlate
        String licensePlate,

        @NotNull
        @DecimalMin(value = "0.001")
        BigDecimal widthMeters,

        @NotNull
        @DecimalMin(value = "0.001")
        BigDecimal lengthMeters,

        @DecimalMin(value = "0.001")
        BigDecimal heightMeters
) {
}
