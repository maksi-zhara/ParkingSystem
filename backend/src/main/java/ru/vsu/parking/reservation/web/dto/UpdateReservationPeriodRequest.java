package ru.vsu.parking.reservation.web.dto;

import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record UpdateReservationPeriodRequest(
        @NotNull OffsetDateTime startsAt,
        @NotNull OffsetDateTime endsAt
) {
}
