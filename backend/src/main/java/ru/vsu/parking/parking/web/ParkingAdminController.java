package ru.vsu.parking.parking.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.vsu.parking.parking.service.ParkingAdminService;
import ru.vsu.parking.parking.web.dto.CreateParkingLevelRequest;
import ru.vsu.parking.parking.web.dto.CreateParkingLotRequest;
import ru.vsu.parking.parking.web.dto.ParkingLayoutResponse;
import ru.vsu.parking.parking.web.dto.ParkingLevelResponse;
import ru.vsu.parking.parking.web.dto.ParkingLotResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingLevelRequest;
import ru.vsu.parking.parking.web.dto.UpdateParkingLotRequest;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class ParkingAdminController {

    private final ParkingAdminService parkingAdminService;

    @GetMapping("/parking-lots")
    public List<ParkingLotResponse> getParkingLots() {
        return parkingAdminService.getParkingLots();
    }

    @GetMapping("/parking-lots/{parkingLotId}/layout")
    public ParkingLayoutResponse getParkingLotLayout(
            @PathVariable UUID parkingLotId
    ) {
        return parkingAdminService.getParkingLotLayout(parkingLotId);
    }

    @PostMapping("/parking-lots")
    public ParkingLotResponse createParkingLot(
            @Valid @RequestBody CreateParkingLotRequest request
    ) {
        return parkingAdminService.createParkingLot(request);
    }

    @PatchMapping("/parking-lots/{parkingLotId}")
    public ParkingLotResponse updateParkingLot(
            @PathVariable UUID parkingLotId,
            @Valid @RequestBody UpdateParkingLotRequest request
    ) {
        return parkingAdminService.updateParkingLot(parkingLotId, request);
    }

    @DeleteMapping("/parking-lots/{parkingLotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteParkingLot(
            @PathVariable UUID parkingLotId
    ) {
        parkingAdminService.deleteParkingLot(parkingLotId);
    }

    @PostMapping("/parking-lots/{parkingLotId}/levels")
    public ParkingLevelResponse createParkingLevel(
            @PathVariable UUID parkingLotId,
            @Valid @RequestBody CreateParkingLevelRequest request
    ) {
        return parkingAdminService.createParkingLevel(parkingLotId, request);
    }

    @PatchMapping("/parking-levels/{parkingLevelId}")
    public ParkingLevelResponse updateParkingLevel(
            @PathVariable UUID parkingLevelId,
            @Valid @RequestBody UpdateParkingLevelRequest request
    ) {
        return parkingAdminService.updateParkingLevel(parkingLevelId, request);
    }

    @DeleteMapping("/parking-levels/{parkingLevelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteParkingLevel(
            @PathVariable UUID parkingLevelId
    ) {
        parkingAdminService.deleteParkingLevel(parkingLevelId);
    }
}
