package ru.vsu.parking.parking.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateParkingLotRequest(
        @NotBlank
        @Size(max = 64)
        String code,

        @NotBlank
        @Size(max = 255)
        String name,

        @Size(max = 500)
        String address,

        Boolean defaultLot,

        Boolean active
) {
}
