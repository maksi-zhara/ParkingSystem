package ru.vsu.parking.reservation.web;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.reservation.domain.ReservationStatus;
import ru.vsu.parking.reservation.service.ReservationService;
import ru.vsu.parking.reservation.web.dto.UserReservationResponse;
import ru.vsu.parking.security.UserPrincipal;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ReservationControllerTest {

    private final ReservationService reservationService = mock(ReservationService.class);
    private final ReservationController controller = new ReservationController(reservationService);

    @Test
    void getCurrentUserActiveReservationsUsesAuthenticatedUserId() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = createPrincipal(userId);
        UserReservationResponse reservation = createReservationResponse(ReservationStatus.RESERVED);

        when(reservationService.getCurrentUserActiveReservations(userId))
                .thenReturn(List.of(reservation));

        List<UserReservationResponse> response = controller.getCurrentUserActiveReservations(principal);

        assertThat(response).containsExactly(reservation);
        verify(reservationService).getCurrentUserActiveReservations(userId);
    }

    @Test
    void getCurrentUserReservationHistoryUsesAuthenticatedUserId() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = createPrincipal(userId);
        UserReservationResponse reservation = createReservationResponse(ReservationStatus.CANCELLED);

        when(reservationService.getCurrentUserReservationHistory(userId))
                .thenReturn(List.of(reservation));

        List<UserReservationResponse> response = controller.getCurrentUserReservationHistory(principal);

        assertThat(response).containsExactly(reservation);
        verify(reservationService).getCurrentUserReservationHistory(userId);
    }

    private UserPrincipal createPrincipal(UUID userId) {
        return new UserPrincipal(
                userId,
                "teacher@vsu.ru",
                "password-hash",
                "Teacher",
                true,
                List.of("TEACHER")
        );
    }

    private UserReservationResponse createReservationResponse(ReservationStatus status) {
        return new UserReservationResponse(
                UUID.randomUUID(),
                status,
                OffsetDateTime.parse("2026-05-25T09:00:00+03:00"),
                OffsetDateTime.parse("2026-05-25T12:00:00+03:00"),
                status == ReservationStatus.CANCELLED
                        ? OffsetDateTime.parse("2026-05-24T18:00:00+03:00")
                        : null,
                status == ReservationStatus.CANCELLED ? "No longer needed" : null,
                OffsetDateTime.parse("2026-05-24T10:00:00+03:00"),
                UUID.randomUUID(),
                "A111AA36",
                "Lada",
                "Vesta",
                UUID.randomUUID(),
                "A01",
                UUID.randomUUID(),
                "MAIN",
                "Основная парковка",
                UUID.randomUUID(),
                "GROUND"
        );
    }
}
