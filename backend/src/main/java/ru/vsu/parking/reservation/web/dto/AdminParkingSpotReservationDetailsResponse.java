package ru.vsu.parking.reservation.web.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AdminParkingSpotReservationDetailsResponse(
        UUID parkingSpotId,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        AdminParkingSpotReservationResponse reservation
) {
}
