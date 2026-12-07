package ru.vsu.parking.parking.web.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ParkingLevelAvailabilityResponse(
        UUID parkingLevelId,
        UUID vehicleId,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        List<ParkingSpotAvailabilityResponse> spots
) {
}
