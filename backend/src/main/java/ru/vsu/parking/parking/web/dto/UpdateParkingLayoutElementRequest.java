package ru.vsu.parking.parking.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import ru.vsu.parking.parking.domain.LayoutElementType;

import java.math.BigDecimal;

public record UpdateParkingLayoutElementRequest(
        LayoutElementType elementType,

        @Size(max = 255)
        String label,

        BigDecimal x,

        BigDecimal y,

        @DecimalMin(value = "0.001")
        BigDecimal displayWidth,

        @DecimalMin(value = "0.001")
        BigDecimal displayHeight,

        BigDecimal rotationDeg,

        @Min(0)
        Integer sortOrder,

        Boolean active
) {
}
