package ru.vsu.parking.parking.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.vsu.parking.parking.domain.LayoutElementType;

import java.math.BigDecimal;

public record CreateParkingLayoutElementRequest(
        @NotNull
        LayoutElementType elementType,

        @Size(max = 255)
        String label,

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

        @Min(0)
        Integer sortOrder,

        Boolean active
) {
}
