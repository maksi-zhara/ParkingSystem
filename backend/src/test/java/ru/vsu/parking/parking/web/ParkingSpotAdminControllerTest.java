package ru.vsu.parking.parking.web;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.parking.service.ParkingSpotAdminService;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class ParkingSpotAdminControllerTest {

    private final ParkingSpotAdminService parkingSpotAdminService = mock(ParkingSpotAdminService.class);
    private final ParkingSpotAdminController controller = new ParkingSpotAdminController(parkingSpotAdminService);

    @Test
    void deleteSpotUsesSelectedSpotId() {
        UUID spotId = UUID.randomUUID();

        controller.deleteSpot(spotId);

        verify(parkingSpotAdminService).deleteSpot(spotId);
    }
}
