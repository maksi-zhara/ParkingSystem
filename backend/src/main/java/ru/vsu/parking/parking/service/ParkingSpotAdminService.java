package ru.vsu.parking.parking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.domain.ParkingSpot;
import ru.vsu.parking.parking.repository.ParkingLevelRepository;
import ru.vsu.parking.parking.repository.ParkingSpotRepository;
import ru.vsu.parking.parking.web.dto.CreateParkingSpotRequest;
import ru.vsu.parking.parking.web.dto.ParkingSpotResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingSpotRequest;
import ru.vsu.parking.reservation.repository.ReservationRepository;

import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParkingSpotAdminService {

    private final ParkingSpotRepository parkingSpotRepository;
    private final ParkingLevelRepository parkingLevelRepository;
    private final ReservationRepository reservationRepository;

    @Transactional
    public ParkingSpotResponse createSpot(UUID parkingLevelId, CreateParkingSpotRequest request) {
        ParkingLevel parkingLevel = parkingLevelRepository.findById(parkingLevelId)
                .orElseThrow(() -> new IllegalArgumentException("Parking level not found: " + parkingLevelId));

        OffsetDateTime now = OffsetDateTime.now();

        ParkingSpot spot = new ParkingSpot();
        spot.setId(UUID.randomUUID());
        spot.setParkingLevel(parkingLevel);
        spot.setCode(request.code());
        spot.setZoneCode(request.zoneCode());
        spot.setSpotType(request.spotType());
        spot.setPlacementType(request.placementType());
        spot.setWidthMeters(request.widthMeters());
        spot.setLengthMeters(request.lengthMeters());
        spot.setX(request.x());
        spot.setY(request.y());
        spot.setDisplayWidth(request.displayWidth());
        spot.setDisplayHeight(request.displayHeight());
        spot.setRotationDeg(request.rotationDeg());
        spot.setActive(request.active() == null || request.active());
        spot.setCreatedAt(now);
        spot.setUpdatedAt(now);

        ParkingSpot savedSpot = parkingSpotRepository.save(spot);

        log.info(
                "Parking spot created: id={}, levelId={}, code={}, zoneCode={}",
                savedSpot.getId(),
                parkingLevelId,
                savedSpot.getCode(),
                savedSpot.getZoneCode()
        );

        return toSpotResponse(savedSpot);
    }

    @Transactional
    public ParkingSpotResponse updateSpot(UUID spotId, UpdateParkingSpotRequest request) {
        ParkingSpot spot = parkingSpotRepository.findById(spotId)
                .orElseThrow(() -> new IllegalArgumentException("Parking spot not found: " + spotId));

        String oldCode = spot.getCode();
        boolean oldActive = spot.isActive();

        updateIfNotNull(request.code(), spot::setCode);
        updateIfNotNull(request.zoneCode(), spot::setZoneCode);
        updateIfNotNull(request.spotType(), spot::setSpotType);
        updateIfNotNull(request.placementType(), spot::setPlacementType);
        updateIfNotNull(request.widthMeters(), spot::setWidthMeters);
        updateIfNotNull(request.lengthMeters(), spot::setLengthMeters);
        updateIfNotNull(request.x(), spot::setX);
        updateIfNotNull(request.y(), spot::setY);
        updateIfNotNull(request.displayWidth(), spot::setDisplayWidth);
        updateIfNotNull(request.displayHeight(), spot::setDisplayHeight);
        updateIfNotNull(request.rotationDeg(), spot::setRotationDeg);
        updateIfNotNull(request.active(), spot::setActive);

        spot.setUpdatedAt(OffsetDateTime.now());

        ParkingSpot savedSpot = parkingSpotRepository.save(spot);

        log.info(
                "Parking spot updated: id={}, oldCode={}, newCode={}, oldActive={}, newActive={}",
                savedSpot.getId(),
                oldCode,
                savedSpot.getCode(),
                oldActive,
                savedSpot.isActive()
        );

        return toSpotResponse(savedSpot);
    }

    @Transactional
    public void deleteSpot(UUID spotId) {
        ParkingSpot spot = parkingSpotRepository.findById(spotId)
                .orElseThrow(() -> new IllegalArgumentException("Parking spot not found: " + spotId));

        if (reservationRepository.existsByParkingSpotId(spotId)) {
            throw new IllegalArgumentException("Cannot delete parking spot with reservations");
        }

        parkingSpotRepository.delete(spot);

        log.info(
                "Parking spot deleted: id={}, levelId={}, code={}",
                spot.getId(),
                spot.getParkingLevel().getId(),
                spot.getCode()
        );
    }

    private <T> void updateIfNotNull(T value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value);
        }
    }

    private ParkingSpotResponse toSpotResponse(ParkingSpot spot) {
        return new ParkingSpotResponse(
                spot.getId(),
                spot.getCode(),
                spot.getZoneCode(),
                spot.getSpotType(),
                spot.getPlacementType(),
                spot.getWidthMeters(),
                spot.getLengthMeters(),
                spot.getX(),
                spot.getY(),
                spot.getDisplayWidth(),
                spot.getDisplayHeight(),
                spot.getRotationDeg(),
                spot.isActive()
        );
    }
}
