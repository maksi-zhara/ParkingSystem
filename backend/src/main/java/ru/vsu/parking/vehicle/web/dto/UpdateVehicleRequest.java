package ru.vsu.parking.vehicle.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import ru.vsu.parking.common.validation.RussianLicensePlate;

import java.math.BigDecimal;

public record UpdateVehicleRequest(
        @Size(max = 32)
        @RussianLicensePlate
        String licensePlate,

        @DecimalMin(value = "0.001")
        BigDecimal widthMeters,

        @DecimalMin(value = "0.001")
        BigDecimal lengthMeters,

        @DecimalMin(value = "0.001")
        BigDecimal heightMeters
) {
}
