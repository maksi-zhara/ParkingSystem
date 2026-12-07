package ru.vsu.parking.reservation.web.dto;

import ru.vsu.parking.reservation.domain.ReservationStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReservationResponse(
        UUID id,
        UUID userId,
        UUID vehicleId,
        UUID parkingSpotId,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        ReservationStatus status,
        OffsetDateTime cancelledAt,
        String cancelReason,
        OffsetDateTime createdAt
) {
}
