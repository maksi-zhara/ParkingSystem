package ru.vsu.parking.reservation.web;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.reservation.service.ReservationService;
import ru.vsu.parking.reservation.web.dto.AdminParkingSpotReservationDetailsResponse;
import ru.vsu.parking.security.UserPrincipal;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ParkingSpotReservationAdminControllerTest {

    private final ReservationService reservationService = mock(ReservationService.class);
    private final ParkingSpotReservationAdminController controller =
            new ParkingSpotReservationAdminController(reservationService);

    @Test
    void getParkingSpotReservationUsesAuthenticatedAdminAndSelectedPeriod() {
        UUID adminId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        OffsetDateTime startsAt = OffsetDateTime.parse("2026-05-25T09:00:00+03:00");
        OffsetDateTime endsAt = OffsetDateTime.parse("2026-05-25T12:00:00+03:00");
        UserPrincipal principal = new UserPrincipal(
                adminId,
                "admin@example.com",
                "hash",
                "Admin",
                true,
                List.of("PARKING_ADMIN")
        );
        AdminParkingSpotReservationDetailsResponse details =
                new AdminParkingSpotReservationDetailsResponse(parkingSpotId, startsAt, endsAt, null);

        when(reservationService.getAdminParkingSpotReservationDetails(adminId, parkingSpotId, startsAt, endsAt))
                .thenReturn(details);

        AdminParkingSpotReservationDetailsResponse response =
                controller.getParkingSpotReservation(principal, parkingSpotId, startsAt, endsAt);

        assertThat(response).isEqualTo(details);
        verify(reservationService).getAdminParkingSpotReservationDetails(adminId, parkingSpotId, startsAt, endsAt);
    }
}
