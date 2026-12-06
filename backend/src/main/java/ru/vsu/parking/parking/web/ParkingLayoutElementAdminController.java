package ru.vsu.parking.parking.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.vsu.parking.parking.service.ParkingLayoutElementAdminService;
import ru.vsu.parking.parking.web.dto.CreateParkingLayoutElementRequest;
import ru.vsu.parking.parking.web.dto.ParkingLayoutElementResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingLayoutElementRequest;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class ParkingLayoutElementAdminController {

    private final ParkingLayoutElementAdminService parkingLayoutElementAdminService;

    @PostMapping("/parking-levels/{parkingLevelId}/layout-elements")
    public ParkingLayoutElementResponse createElement(
            @PathVariable UUID parkingLevelId,
            @Valid @RequestBody CreateParkingLayoutElementRequest request
    ) {
        return parkingLayoutElementAdminService.createElement(parkingLevelId, request);
    }

    @PatchMapping("/parking-layout-elements/{elementId}")
    public ParkingLayoutElementResponse updateElement(
            @PathVariable UUID elementId,
            @Valid @RequestBody UpdateParkingLayoutElementRequest request
    ) {
        return parkingLayoutElementAdminService.updateElement(elementId, request);
    }

    @DeleteMapping("/parking-layout-elements/{elementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteElement(
            @PathVariable UUID elementId
    ) {
        parkingLayoutElementAdminService.deleteElement(elementId);
    }
}
