package ru.vsu.parking.reservation.web.dto;

import ru.vsu.parking.reservation.domain.ReservationStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UserReservationResponse(
        UUID id,
        ReservationStatus status,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        OffsetDateTime cancelledAt,
        String cancelReason,
        OffsetDateTime createdAt,
        UUID vehicleId,
        String vehicleLicensePlate,
        String vehicleBrand,
        String vehicleModel,
        UUID parkingSpotId,
        String parkingSpotCode,
        UUID parkingLotId,
        String parkingLotCode,
        String parkingLotName,
        UUID parkingLevelId,
        String parkingLevelCode
) {
}
