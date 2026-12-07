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
import ru.vsu.parking.parking.service.ParkingSpotAdminService;
import ru.vsu.parking.parking.web.dto.CreateParkingSpotRequest;
import ru.vsu.parking.parking.web.dto.ParkingSpotResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingSpotRequest;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class ParkingSpotAdminController {

    private final ParkingSpotAdminService parkingSpotAdminService;

    @PostMapping("/parking-levels/{parkingLevelId}/spots")
    public ParkingSpotResponse createSpot(
            @PathVariable UUID parkingLevelId,
            @Valid @RequestBody CreateParkingSpotRequest request
    ) {
        return parkingSpotAdminService.createSpot(parkingLevelId, request);
    }

    @PatchMapping("/parking-spots/{spotId}")
    public ParkingSpotResponse updateSpot(
            @PathVariable UUID spotId,
            @Valid @RequestBody UpdateParkingSpotRequest request
    ) {
        return parkingSpotAdminService.updateSpot(spotId, request);
    }

    @DeleteMapping("/parking-spots/{spotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSpot(
            @PathVariable UUID spotId
    ) {
        parkingSpotAdminService.deleteSpot(spotId);
    }
}
