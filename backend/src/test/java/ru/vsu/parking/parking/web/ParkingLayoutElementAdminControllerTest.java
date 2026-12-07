package ru.vsu.parking.parking.web;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.parking.service.ParkingLayoutElementAdminService;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class ParkingLayoutElementAdminControllerTest {

    private final ParkingLayoutElementAdminService parkingLayoutElementAdminService =
            mock(ParkingLayoutElementAdminService.class);
    private final ParkingLayoutElementAdminController controller =
            new ParkingLayoutElementAdminController(parkingLayoutElementAdminService);

    @Test
    void deleteElementUsesSelectedElementId() {
        UUID elementId = UUID.randomUUID();

        controller.deleteElement(elementId);

        verify(parkingLayoutElementAdminService).deleteElement(elementId);
    }
}
