package ru.vsu.parking.parking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.domain.ParkingLayoutElement;
import ru.vsu.parking.parking.domain.ParkingLot;
import ru.vsu.parking.parking.domain.ParkingSpot;
import ru.vsu.parking.parking.repository.ParkingLevelRepository;
import ru.vsu.parking.parking.repository.ParkingLayoutElementRepository;
import ru.vsu.parking.parking.repository.ParkingLotRepository;
import ru.vsu.parking.parking.repository.ParkingSpotRepository;
import ru.vsu.parking.parking.web.dto.CreateParkingLevelRequest;
import ru.vsu.parking.parking.web.dto.CreateParkingLotRequest;
import ru.vsu.parking.parking.web.dto.ParkingLayoutElementResponse;
import ru.vsu.parking.parking.web.dto.ParkingLayoutResponse;
import ru.vsu.parking.parking.web.dto.ParkingLevelResponse;
import ru.vsu.parking.parking.web.dto.ParkingLotResponse;
import ru.vsu.parking.parking.web.dto.ParkingSpotResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingLevelRequest;
import ru.vsu.parking.parking.web.dto.UpdateParkingLotRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParkingAdminService {

    private final ParkingLotRepository parkingLotRepository;
    private final ParkingLevelRepository parkingLevelRepository;
    private final ParkingSpotRepository parkingSpotRepository;
    private final ParkingLayoutElementRepository parkingLayoutElementRepository;

    @Transactional(readOnly = true)
    public List<ParkingLotResponse> getParkingLots() {
        return parkingLotRepository.findAllByOrderByCodeAsc()
                .stream()
                .map(this::toParkingLotResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ParkingLayoutResponse getParkingLotLayout(UUID parkingLotId) {
        ParkingLot parkingLot = parkingLotRepository.findById(parkingLotId)
                .orElseThrow(() -> new IllegalArgumentException("Parking lot not found: " + parkingLotId));

        List<ParkingLevelResponse> levels = parkingLevelRepository
                .findByParkingLotIdOrderBySortOrderAsc(parkingLot.getId())
                .stream()
                .map(this::toParkingLevelResponseWithSpots)
                .toList();

        return new ParkingLayoutResponse(
                parkingLot.getId(),
                parkingLot.getCode(),
                parkingLot.getName(),
                parkingLot.getAddress(),
                levels
        );
    }

    @Transactional
    public ParkingLotResponse createParkingLot(CreateParkingLotRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        boolean defaultLot = request.defaultLot() != null && request.defaultLot();

        if (defaultLot) {
            clearDefaultLotsExcept(null, now);
        }

        ParkingLot parkingLot = new ParkingLot();
        parkingLot.setId(UUID.randomUUID());
        parkingLot.setCode(request.code());
        parkingLot.setName(request.name());
        parkingLot.setAddress(request.address());
        parkingLot.setDefaultLot(defaultLot);
        parkingLot.setActive(request.active() == null || request.active());
        parkingLot.setCreatedAt(now);
        parkingLot.setUpdatedAt(now);

        ParkingLot savedParkingLot = parkingLotRepository.save(parkingLot);

        log.info(
                "Parking lot created: id={}, code={}, name={}, defaultLot={}, active={}",
                savedParkingLot.getId(),
                savedParkingLot.getCode(),
                savedParkingLot.getName(),
                savedParkingLot.isDefaultLot(),
                savedParkingLot.isActive()
        );

        return toParkingLotResponse(savedParkingLot);
    }

    @Transactional
    public ParkingLotResponse updateParkingLot(UUID parkingLotId, UpdateParkingLotRequest request) {
        ParkingLot parkingLot = parkingLotRepository.findById(parkingLotId)
                .orElseThrow(() -> new IllegalArgumentException("Parking lot not found: " + parkingLotId));

        String oldCode = parkingLot.getCode();
        boolean oldDefaultLot = parkingLot.isDefaultLot();
        boolean oldActive = parkingLot.isActive();

        updateIfNotNull(request.code(), parkingLot::setCode);
        updateIfNotNull(request.name(), parkingLot::setName);
        updateIfNotNull(request.address(), parkingLot::setAddress);
        updateIfNotNull(request.active(), parkingLot::setActive);

        OffsetDateTime now = OffsetDateTime.now();
        if (Boolean.TRUE.equals(request.defaultLot())) {
            clearDefaultLotsExcept(parkingLot.getId(), now);
            parkingLot.setDefaultLot(true);
        } else if (Boolean.FALSE.equals(request.defaultLot())) {
            parkingLot.setDefaultLot(false);
        }

        parkingLot.setUpdatedAt(now);

        ParkingLot savedParkingLot = parkingLotRepository.save(parkingLot);

        log.info(
                "Parking lot updated: id={}, oldCode={}, newCode={}, oldDefaultLot={}, newDefaultLot={}, oldActive={}, newActive={}",
                savedParkingLot.getId(),
                oldCode,
                savedParkingLot.getCode(),
                oldDefaultLot,
                savedParkingLot.isDefaultLot(),
                oldActive,
                savedParkingLot.isActive()
        );

        return toParkingLotResponse(savedParkingLot);
    }

    @Transactional
    public void deleteParkingLot(UUID parkingLotId) {
        ParkingLot parkingLot = parkingLotRepository.findById(parkingLotId)
                .orElseThrow(() -> new IllegalArgumentException("Parking lot not found: " + parkingLotId));

        if (parkingLot.isDefaultLot()) {
            throw new IllegalArgumentException("Cannot delete default parking lot");
        }
        if (parkingLevelRepository.existsByParkingLotId(parkingLotId)) {
            throw new IllegalArgumentException("Cannot delete parking lot with levels");
        }

        parkingLotRepository.delete(parkingLot);

        log.info("Parking lot deleted: id={}, code={}", parkingLot.getId(), parkingLot.getCode());
    }

    @Transactional
    public ParkingLevelResponse createParkingLevel(UUID parkingLotId, CreateParkingLevelRequest request) {
        ParkingLot parkingLot = parkingLotRepository.findById(parkingLotId)
                .orElseThrow(() -> new IllegalArgumentException("Parking lot not found: " + parkingLotId));

        OffsetDateTime now = OffsetDateTime.now();

        ParkingLevel parkingLevel = new ParkingLevel();
        parkingLevel.setId(UUID.randomUUID());
        parkingLevel.setParkingLot(parkingLot);
        parkingLevel.setCode(request.code());
        parkingLevel.setName(request.name());
        parkingLevel.setLevelType(request.levelType());
        parkingLevel.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        parkingLevel.setSchemeWidth(request.schemeWidth());
        parkingLevel.setSchemeHeight(request.schemeHeight());
        parkingLevel.setBackgroundImageUrl(request.backgroundImageUrl());
        parkingLevel.setActive(request.active() == null || request.active());
        parkingLevel.setCreatedAt(now);
        parkingLevel.setUpdatedAt(now);

        ParkingLevel savedParkingLevel = parkingLevelRepository.save(parkingLevel);

        log.info(
                "Parking level created: parkingLotId={}, levelId={}, code={}, levelType={}, active={}",
                parkingLotId,
                savedParkingLevel.getId(),
                savedParkingLevel.getCode(),
                savedParkingLevel.getLevelType(),
                savedParkingLevel.isActive()
        );

        return toParkingLevelResponse(savedParkingLevel);
    }

    @Transactional
    public ParkingLevelResponse updateParkingLevel(UUID parkingLevelId, UpdateParkingLevelRequest request) {
        ParkingLevel parkingLevel = parkingLevelRepository.findById(parkingLevelId)
                .orElseThrow(() -> new IllegalArgumentException("Parking level not found: " + parkingLevelId));

        String oldCode = parkingLevel.getCode();
        var oldLevelType = parkingLevel.getLevelType();
        boolean oldActive = parkingLevel.isActive();

        updateIfNotNull(request.code(), parkingLevel::setCode);
        updateIfNotNull(request.name(), parkingLevel::setName);
        updateIfNotNull(request.levelType(), parkingLevel::setLevelType);
        updateIfNotNull(request.sortOrder(), parkingLevel::setSortOrder);
        updateIfNotNull(request.schemeWidth(), parkingLevel::setSchemeWidth);
        updateIfNotNull(request.schemeHeight(), parkingLevel::setSchemeHeight);
        updateIfNotNull(request.backgroundImageUrl(), parkingLevel::setBackgroundImageUrl);
        updateIfNotNull(request.active(), parkingLevel::setActive);

        parkingLevel.setUpdatedAt(OffsetDateTime.now());

        ParkingLevel savedParkingLevel = parkingLevelRepository.save(parkingLevel);

        log.info(
                "Parking level updated: levelId={}, oldCode={}, newCode={}, oldLevelType={}, newLevelType={}, oldActive={}, newActive={}",
                savedParkingLevel.getId(),
                oldCode,
                savedParkingLevel.getCode(),
                oldLevelType,
                savedParkingLevel.getLevelType(),
                oldActive,
                savedParkingLevel.isActive()
        );

        return toParkingLevelResponse(savedParkingLevel);
    }

    @Transactional
    public void deleteParkingLevel(UUID parkingLevelId) {
        ParkingLevel parkingLevel = parkingLevelRepository.findById(parkingLevelId)
                .orElseThrow(() -> new IllegalArgumentException("Parking level not found: " + parkingLevelId));

        if (parkingSpotRepository.existsByParkingLevelId(parkingLevelId)) {
            throw new IllegalArgumentException("Cannot delete parking level with spots");
        }
        if (parkingLayoutElementRepository.existsByParkingLevelId(parkingLevelId)) {
            throw new IllegalArgumentException("Cannot delete parking level with layout elements");
        }

        parkingLevelRepository.delete(parkingLevel);

        log.info(
                "Parking level deleted: id={}, parkingLotId={}, code={}",
                parkingLevel.getId(),
                parkingLevel.getParkingLot().getId(),
                parkingLevel.getCode()
        );
    }

    private void clearDefaultLotsExcept(UUID parkingLotIdToKeep, OffsetDateTime updatedAt) {
        parkingLotRepository.findByDefaultLotTrue()
                .stream()
                .filter(parkingLot -> parkingLotIdToKeep == null || !parkingLotIdToKeep.equals(parkingLot.getId()))
                .forEach(parkingLot -> {
                    parkingLot.setDefaultLot(false);
                    parkingLot.setUpdatedAt(updatedAt);
                    parkingLotRepository.save(parkingLot);

                    log.info("Parking lot default flag cleared: id={}, code={}", parkingLot.getId(), parkingLot.getCode());
                });
    }

    private <T> void updateIfNotNull(T value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value);
        }
    }

    private ParkingLotResponse toParkingLotResponse(ParkingLot parkingLot) {
        return new ParkingLotResponse(
                parkingLot.getId(),
                parkingLot.getCode(),
                parkingLot.getName(),
                parkingLot.getAddress(),
                parkingLot.isDefaultLot(),
                parkingLot.isActive()
        );
    }

    private ParkingLevelResponse toParkingLevelResponse(ParkingLevel parkingLevel) {
        return new ParkingLevelResponse(
                parkingLevel.getId(),
                parkingLevel.getCode(),
                parkingLevel.getName(),
                parkingLevel.getLevelType(),
                parkingLevel.getSortOrder(),
                parkingLevel.getSchemeWidth(),
                parkingLevel.getSchemeHeight(),
                parkingLevel.getBackgroundImageUrl(),
                parkingLevel.isActive(),
                List.of(),
                List.of()
        );
    }

    private ParkingLevelResponse toParkingLevelResponseWithSpots(ParkingLevel parkingLevel) {
        List<ParkingSpotResponse> spots = parkingSpotRepository
                .findByParkingLevelIdOrderByCodeAsc(parkingLevel.getId())
                .stream()
                .map(this::toParkingSpotResponse)
                .toList();
        List<ParkingLayoutElementResponse> elements = parkingLayoutElementRepository
                .findByParkingLevelIdOrderBySortOrderAscLabelAsc(parkingLevel.getId())
                .stream()
                .map(this::toParkingLayoutElementResponse)
                .toList();

        return new ParkingLevelResponse(
                parkingLevel.getId(),
                parkingLevel.getCode(),
                parkingLevel.getName(),
                parkingLevel.getLevelType(),
                parkingLevel.getSortOrder(),
                parkingLevel.getSchemeWidth(),
                parkingLevel.getSchemeHeight(),
                parkingLevel.getBackgroundImageUrl(),
                parkingLevel.isActive(),
                spots,
                elements
        );
    }

    private ParkingSpotResponse toParkingSpotResponse(ParkingSpot parkingSpot) {
        return new ParkingSpotResponse(
                parkingSpot.getId(),
                parkingSpot.getCode(),
                parkingSpot.getZoneCode(),
                parkingSpot.getSpotType(),
                parkingSpot.getPlacementType(),
                parkingSpot.getWidthMeters(),
                parkingSpot.getLengthMeters(),
                parkingSpot.getX(),
                parkingSpot.getY(),
                parkingSpot.getDisplayWidth(),
                parkingSpot.getDisplayHeight(),
                parkingSpot.getRotationDeg(),
                parkingSpot.isActive()
        );
    }

    private ParkingLayoutElementResponse toParkingLayoutElementResponse(ParkingLayoutElement element) {
        return new ParkingLayoutElementResponse(
                element.getId(),
                element.getElementType(),
                element.getLabel(),
                element.getX(),
                element.getY(),
                element.getDisplayWidth(),
                element.getDisplayHeight(),
                element.getRotationDeg(),
                element.getSortOrder(),
                element.isActive()
        );
    }
}
