package ru.vsu.parking.vehicle.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.vsu.parking.security.UserPrincipal;
import ru.vsu.parking.vehicle.service.VehicleService;
import ru.vsu.parking.vehicle.web.dto.CreateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.UpdateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.VehicleResponse;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;

    @GetMapping
    public List<VehicleResponse> getCurrentUserVehicles(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return vehicleService.getCurrentUserVehicles(principal.getId());
    }

    @PostMapping
    public VehicleResponse createVehicle(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateVehicleRequest request
    ) {
        return vehicleService.createVehicle(principal.getId(), request);
    }

    @PatchMapping("/{vehicleId}")
    public VehicleResponse updateVehicle(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID vehicleId,
            @Valid @RequestBody UpdateVehicleRequest request
    ) {
        return vehicleService.updateVehicle(principal.getId(), vehicleId, request);
    }

    @PostMapping("/{vehicleId}/deactivate")
    public VehicleResponse deactivateVehicle(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID vehicleId
    ) {
        return vehicleService.deactivateVehicle(principal.getId(), vehicleId);
    }
}
