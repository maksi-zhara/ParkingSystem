package ru.vsu.parking.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import ru.vsu.parking.reservation.service.ReservationConflictException;

import static org.assertj.core.api.Assertions.assertThat;

public class RestExceptionHandlerTest {

    private final RestExceptionHandler handler = new RestExceptionHandler();

    @Test
    void reservationConflictReturnsConflictErrorResponse() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/reservations");

        ApiErrorResponse response = handler.handleReservationConflictException(
                new ReservationConflictException("Parking spot is already reserved for selected period"),
                request
        );

        assertThat(response.status()).isEqualTo(409);
        assertThat(response.error()).isEqualTo("Конфликт");
        assertThat(response.message()).isEqualTo("Парковочное место уже занято на выбранный период");
        assertThat(response.path()).isEqualTo("/api/reservations");
    }

    @Test
    void illegalArgumentReturnsTranslatedRussianMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/vehicles");

        ApiErrorResponse response = handler.handleIllegalArgumentException(
                new IllegalArgumentException("Vehicle not found: 123"),
                request
        );

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.message()).isEqualTo("Автомобиль не найден");
    }

    @Test
    void pastReservationStartReturnsRussianMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/reservations");

        ApiErrorResponse response = handler.handleIllegalArgumentException(
                new IllegalArgumentException("Reservation start must be in the future"),
                request
        );

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.message()).isEqualTo("Нельзя создать или перенести бронь на время, которое уже прошло");
    }

    @Test
    void unexpectedExceptionReturnsGenericRussianMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/parking-lots/default/layout");

        ApiErrorResponse response = handler.handleException(new RuntimeException("Database is unavailable"), request);

        assertThat(response.status()).isEqualTo(500);
        assertThat(response.message()).isEqualTo("Внутренняя ошибка сервера");
        assertThat(response.path()).isEqualTo("/api/parking-lots/default/layout");
    }
}
