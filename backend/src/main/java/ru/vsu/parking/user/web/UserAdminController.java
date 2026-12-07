package ru.vsu.parking.user.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
import ru.vsu.parking.user.service.UserAdminService;
import ru.vsu.parking.user.web.dto.AdminUserResponse;
import ru.vsu.parking.user.web.dto.UpdateUserParkingAccessRequest;
import ru.vsu.parking.vehicle.service.VehicleService;
import ru.vsu.parking.vehicle.web.dto.CreateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.UpdateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.VehicleResponse;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserAdminService userAdminService;
    private final VehicleService vehicleService;
    private final ReservationService reservationService;

    @GetMapping
    public List<AdminUserResponse> getUsers() {
        return userAdminService.getUsers();
    }

    @PutMapping("/{userId}/parking-lots")
    public AdminUserResponse updateUserParkingAccess(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserParkingAccessRequest request
    ) {
        return userAdminService.updateUserParkingAccess(principal.getId(), userId, request);
    }

    @GetMapping("/{userId}/vehicles")
    public List<VehicleResponse> getUserVehicles(@PathVariable UUID userId) {
        return vehicleService.getUserVehicles(userId);
    }

    @PostMapping("/{userId}/vehicles")
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse createUserVehicle(
            @PathVariable UUID userId,
            @Valid @RequestBody CreateVehicleRequest request
    ) {
        return vehicleService.createVehicle(userId, request);
    }

    @PatchMapping("/{userId}/vehicles/{vehicleId}")
    public VehicleResponse updateUserVehicle(
            @PathVariable UUID userId,
            @PathVariable UUID vehicleId,
            @Valid @RequestBody UpdateVehicleRequest request
    ) {
        return vehicleService.updateUserVehicle(userId, vehicleId, request);
    }

    @PostMapping("/{userId}/vehicles/{vehicleId}/deactivate")
    public VehicleResponse deactivateUserVehicle(
            @PathVariable UUID userId,
            @PathVariable UUID vehicleId
    ) {
        return vehicleService.deactivateUserVehicle(userId, vehicleId);
    }

    @GetMapping("/{userId}/reservations/active")
    public List<UserReservationResponse> getUserActiveReservations(@PathVariable UUID userId) {
        return reservationService.getCurrentUserActiveReservations(userId);
    }

    @GetMapping("/{userId}/reservations/history")
    public List<UserReservationResponse> getUserReservationHistory(@PathVariable UUID userId) {
        return reservationService.getCurrentUserReservationHistory(userId);
    }

    @PostMapping("/{userId}/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse createUserReservation(
            @PathVariable UUID userId,
            @Valid @RequestBody CreateReservationRequest request
    ) {
        return reservationService.createReservation(userId, true, request);
    }

    @PostMapping("/{userId}/reservations/{reservationId}/cancel")
    public ReservationResponse cancelUserReservation(
            @PathVariable UUID userId,
            @PathVariable UUID reservationId,
            @Valid @RequestBody(required = false) CancelReservationRequest request
    ) {
        CancelReservationRequest safeRequest = request == null
                ? new CancelReservationRequest(null)
                : request;

        return reservationService.cancelReservation(userId, reservationId, safeRequest);
    }

    @PatchMapping("/{userId}/reservations/{reservationId}/period")
    public ReservationResponse updateUserReservationPeriod(
            @PathVariable UUID userId,
            @PathVariable UUID reservationId,
            @Valid @RequestBody UpdateReservationPeriodRequest request
    ) {
        return reservationService.updateReservationPeriod(userId, true, reservationId, request);
    }
}
