package ru.vsu.parking.parking.web.dto;

import java.util.List;
import java.util.UUID;

public record ParkingLayoutResponse(
        UUID parkingLotId,
        String parkingLotCode,
        String parkingLotName,
        String address,
        List<ParkingLevelResponse> levels
) {
}
