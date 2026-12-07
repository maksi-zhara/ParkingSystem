package ru.vsu.parking.parking.web;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.parking.service.ParkingAdminService;
import ru.vsu.parking.parking.web.dto.ParkingLayoutResponse;
import ru.vsu.parking.parking.web.dto.ParkingLotResponse;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ParkingAdminControllerTest {

    private final ParkingAdminService parkingAdminService = mock(ParkingAdminService.class);
    private final ParkingAdminController controller = new ParkingAdminController(parkingAdminService);

    @Test
    void getParkingLotsReturnsServiceResponse() {
        ParkingLotResponse parkingLot = new ParkingLotResponse(
                UUID.randomUUID(),
                "UNDERGROUND_TEST",
                "Подземная парковка",
                "Учебный корпус",
                false,
                true
        );

        when(parkingAdminService.getParkingLots()).thenReturn(List.of(parkingLot));

        List<ParkingLotResponse> response = controller.getParkingLots();

        assertThat(response).containsExactly(parkingLot);
        verify(parkingAdminService).getParkingLots();
    }

    @Test
    void getParkingLotLayoutUsesSelectedParkingLotId() {
        UUID parkingLotId = UUID.randomUUID();
        ParkingLayoutResponse layout = new ParkingLayoutResponse(
                parkingLotId,
                "VSU_MAIN",
                "Парковка ВГУ",
                "Воронежский государственный университет",
                List.of()
        );

        when(parkingAdminService.getParkingLotLayout(parkingLotId)).thenReturn(layout);

        ParkingLayoutResponse response = controller.getParkingLotLayout(parkingLotId);

        assertThat(response).isEqualTo(layout);
        verify(parkingAdminService).getParkingLotLayout(parkingLotId);
    }

    @Test
    void deleteParkingLotUsesSelectedParkingLotId() {
        UUID parkingLotId = UUID.randomUUID();

        controller.deleteParkingLot(parkingLotId);

        verify(parkingAdminService).deleteParkingLot(parkingLotId);
    }

    @Test
    void deleteParkingLevelUsesSelectedParkingLevelId() {
        UUID parkingLevelId = UUID.randomUUID();

        controller.deleteParkingLevel(parkingLevelId);

        verify(parkingAdminService).deleteParkingLevel(parkingLevelId);
    }
}
