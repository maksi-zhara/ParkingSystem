package ru.vsu.parking.user.web;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.reservation.domain.ReservationStatus;
import ru.vsu.parking.reservation.service.ReservationService;
import ru.vsu.parking.reservation.web.dto.CreateReservationRequest;
import ru.vsu.parking.reservation.web.dto.ReservationResponse;
import ru.vsu.parking.reservation.web.dto.UpdateReservationPeriodRequest;
import ru.vsu.parking.security.UserPrincipal;
import ru.vsu.parking.user.service.UserAdminService;
import ru.vsu.parking.user.web.dto.AdminUserResponse;
import ru.vsu.parking.user.web.dto.UpdateUserParkingAccessRequest;
import ru.vsu.parking.vehicle.service.VehicleService;
import ru.vsu.parking.vehicle.web.dto.CreateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.VehicleResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class UserAdminControllerTest {

    private final UserAdminService userAdminService = mock(UserAdminService.class);
    private final VehicleService vehicleService = mock(VehicleService.class);
    private final ReservationService reservationService = mock(ReservationService.class);
    private final UserAdminController controller = new UserAdminController(
            userAdminService,
            vehicleService,
            reservationService
    );

    @Test
    void getUsersReturnsServiceResponse() {
        AdminUserResponse user = createUserResponse(UUID.randomUUID(), List.of(UUID.randomUUID()));

        when(userAdminService.getUsers()).thenReturn(List.of(user));

        List<AdminUserResponse> response = controller.getUsers();

        assertThat(response).containsExactly(user);
        verify(userAdminService).getUsers();
    }

    @Test
    void updateUserParkingAccessUsesAuthenticatedAdminId() {
        UUID adminId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID parkingLotId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(
                adminId,
                "admin@vsu.ru",
                "password-hash",
                "Admin",
                true,
                List.of("PARKING_ADMIN")
        );
        UpdateUserParkingAccessRequest request = new UpdateUserParkingAccessRequest(List.of(parkingLotId));
        AdminUserResponse updatedUser = createUserResponse(userId, List.of(parkingLotId));

        when(userAdminService.updateUserParkingAccess(adminId, userId, request))
                .thenReturn(updatedUser);

        AdminUserResponse response = controller.updateUserParkingAccess(principal, userId, request);

        assertThat(response).isSameAs(updatedUser);
        verify(userAdminService).updateUserParkingAccess(adminId, userId, request);
    }

    @Test
    void createUserVehicleDelegatesToVehicleService() {
        UUID userId = UUID.randomUUID();
        CreateVehicleRequest request = new CreateVehicleRequest(
                "A111AA36",
                new BigDecimal("1.800"),
                new BigDecimal("4.410"),
                null
        );
        VehicleResponse vehicle = new VehicleResponse(
                UUID.randomUUID(),
                "A111AA36",
                null,
                null,
                new BigDecimal("1.800"),
                new BigDecimal("4.410"),
                null,
                true
        );

        when(vehicleService.createVehicle(userId, request)).thenReturn(vehicle);

        VehicleResponse response = controller.createUserVehicle(userId, request);

        assertThat(response).isSameAs(vehicle);
        verify(vehicleService).createVehicle(userId, request);
    }

    @Test
    void updateUserReservationPeriodBypassesParkingLotAccessCheck() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        UpdateReservationPeriodRequest request = new UpdateReservationPeriodRequest(
                OffsetDateTime.parse("2026-05-25T10:00:00+03:00"),
                OffsetDateTime.parse("2026-05-25T12:00:00+03:00")
        );
        ReservationResponse reservation = new ReservationResponse(
                reservationId,
                userId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                request.startsAt(),
                request.endsAt(),
                ReservationStatus.RESERVED,
                null,
                null,
                OffsetDateTime.parse("2026-05-24T10:00:00+03:00")
        );

        when(reservationService.updateReservationPeriod(userId, true, reservationId, request))
                .thenReturn(reservation);

        ReservationResponse response = controller.updateUserReservationPeriod(userId, reservationId, request);

        assertThat(response).isSameAs(reservation);
        verify(reservationService).updateReservationPeriod(userId, true, reservationId, request);
    }

    @Test
    void createUserReservationUsesParkingAdminMode() {
        UUID userId = UUID.randomUUID();
        CreateReservationRequest request = new CreateReservationRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-05-25T10:00:00+03:00"),
                OffsetDateTime.parse("2026-05-25T12:00:00+03:00")
        );
        ReservationResponse reservation = new ReservationResponse(
                UUID.randomUUID(),
                userId,
                request.vehicleId(),
                request.parkingSpotId(),
                request.startsAt(),
                request.endsAt(),
                ReservationStatus.RESERVED,
                null,
                null,
                OffsetDateTime.parse("2026-05-24T10:00:00+03:00")
        );

        when(reservationService.createReservation(userId, true, request))
                .thenReturn(reservation);

        ReservationResponse response = controller.createUserReservation(userId, request);

        assertThat(response).isSameAs(reservation);
        verify(reservationService).createReservation(userId, true, request);
    }

    private AdminUserResponse createUserResponse(UUID userId, List<UUID> parkingLotIds) {
        return new AdminUserResponse(
                userId,
                "teacher@vsu.ru",
                "Teacher",
                List.of("TEACHER"),
                parkingLotIds
        );
    }
}
