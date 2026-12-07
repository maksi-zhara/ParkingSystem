package ru.vsu.parking.parking.web;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.vsu.parking.parking.service.ParkingLayoutService;
import ru.vsu.parking.parking.web.dto.ParkingLayoutResponse;
import ru.vsu.parking.parking.web.dto.ParkingLotResponse;
import ru.vsu.parking.security.UserPrincipal;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/parking-lots")
@RequiredArgsConstructor
public class ParkingLayoutController {

    private final ParkingLayoutService parkingLayoutService;

    @GetMapping("/available")
    public List<ParkingLotResponse> getAvailableParkingLots(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return parkingLayoutService.getAvailableParkingLots(
                principal.getId(),
                principal.getRoleCodes().contains("PARKING_ADMIN")
        );
    }

    @GetMapping("/default/layout")
    public ParkingLayoutResponse getDefaultLayout(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return parkingLayoutService.getDefaultLayout(
                principal.getId(),
                principal.getRoleCodes().contains("PARKING_ADMIN")
        );
    }

    @GetMapping("/{parkingLotId}/layout")
    public ParkingLayoutResponse getLayout(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID parkingLotId
    ) {
        return parkingLayoutService.getLayout(
                principal.getId(),
                parkingLotId,
                principal.getRoleCodes().contains("PARKING_ADMIN")
        );
    }
}
