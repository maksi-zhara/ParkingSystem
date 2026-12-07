package ru.vsu.parking.reservation.web.dto;

import ru.vsu.parking.reservation.domain.ReservationStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AdminParkingSpotReservationResponse(
        UUID reservationId,
        ReservationStatus status,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        UUID userId,
        String userFullName,
        String userEmail,
        UUID vehicleId,
        String vehicleLicensePlate,
        UUID parkingSpotId,
        String parkingSpotCode,
        UUID parkingLevelId,
        String parkingLevelCode
) {
}
