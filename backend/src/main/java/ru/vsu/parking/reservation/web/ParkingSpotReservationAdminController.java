package ru.vsu.parking.reservation.web;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.vsu.parking.reservation.service.ReservationService;
import ru.vsu.parking.reservation.web.dto.AdminParkingSpotReservationDetailsResponse;
import ru.vsu.parking.security.UserPrincipal;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/parking-spots")
@RequiredArgsConstructor
public class ParkingSpotReservationAdminController {

    private final ReservationService reservationService;

    @GetMapping("/{parkingSpotId}/reservation")
    public AdminParkingSpotReservationDetailsResponse getParkingSpotReservation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID parkingSpotId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startsAt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime endsAt
    ) {
        return reservationService.getAdminParkingSpotReservationDetails(
                principal.getId(),
                parkingSpotId,
                startsAt,
                endsAt
        );
    }
}
