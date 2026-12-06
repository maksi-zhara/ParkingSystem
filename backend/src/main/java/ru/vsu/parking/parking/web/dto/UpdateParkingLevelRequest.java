package ru.vsu.parking.parking.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import ru.vsu.parking.parking.domain.LevelType;

import java.math.BigDecimal;

public record UpdateParkingLevelRequest(
        @Size(max = 64)
        String code,

        @Size(max = 255)
        String name,

        LevelType levelType,

        @Min(0)
        Integer sortOrder,

        @DecimalMin(value = "0.001")
        BigDecimal schemeWidth,

        @DecimalMin(value = "0.001")
        BigDecimal schemeHeight,

        @Size(max = 1000)
        String backgroundImageUrl,

        Boolean active
) {
}
