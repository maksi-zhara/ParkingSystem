package ru.vsu.parking.parking.web;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.vsu.parking.parking.service.ParkingAvailabilityService;
import ru.vsu.parking.parking.web.dto.ParkingLevelAvailabilityResponse;
import ru.vsu.parking.security.UserPrincipal;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/parking")
@RequiredArgsConstructor
public class ParkingAvailabilityController {

    private final ParkingAvailabilityService parkingAvailabilityService;

    @GetMapping("/levels/{parkingLevelId}/availability")
    public ParkingLevelAvailabilityResponse getLevelAvailability(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID parkingLevelId,
            @RequestParam(required = false) UUID vehicleId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startsAt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime endsAt
    ) {
        return parkingAvailabilityService.getLevelAvailability(
                principal.getId(),
                principal.getRoleCodes().contains("PARKING_ADMIN"),
                parkingLevelId,
                vehicleId,
                startsAt,
                endsAt
        );
    }
}
