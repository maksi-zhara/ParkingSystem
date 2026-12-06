package ru.vsu.parking.reservation.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.vsu.parking.reservation.service.ReservationService;
import ru.vsu.parking.reservation.web.dto.CancelReservationRequest;
import ru.vsu.parking.reservation.web.dto.CreateReservationRequest;
import ru.vsu.parking.reservation.web.dto.ReservationResponse;
import ru.vsu.parking.reservation.web.dto.UpdateReservationPeriodRequest;
import ru.vsu.parking.reservation.web.dto.UserReservationResponse;
import ru.vsu.parking.security.UserPrincipal;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping("/my/active")
    public List<UserReservationResponse> getCurrentUserActiveReservations(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return reservationService.getCurrentUserActiveReservations(principal.getId());
    }

    @GetMapping("/my/history")
    public List<UserReservationResponse> getCurrentUserReservationHistory(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return reservationService.getCurrentUserReservationHistory(principal.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse createReservation(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateReservationRequest request
    ) {
        return reservationService.createReservation(
                principal.getId(),
                principal.getRoleCodes().contains("PARKING_ADMIN"),
                request
        );
    }

    @PostMapping("/{reservationId}/cancel")
    public ReservationResponse cancelReservation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID reservationId,
            @Valid @RequestBody(required = false) CancelReservationRequest request
    ) {
        CancelReservationRequest safeRequest = request == null
                ? new CancelReservationRequest(null)
                : request;

        return reservationService.cancelReservation(principal.getId(), reservationId, safeRequest);
    }

    @PatchMapping("/{reservationId}/period")
    public ReservationResponse updateReservationPeriod(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID reservationId,
            @Valid @RequestBody UpdateReservationPeriodRequest request
    ) {
        return reservationService.updateReservationPeriod(
                principal.getId(),
                principal.getRoleCodes().contains("PARKING_ADMIN"),
                reservationId,
                request
        );
    }
}
