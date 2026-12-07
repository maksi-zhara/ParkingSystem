package ru.vsu.parking.parking.service;

import lombok.RequiredArgsConstructor;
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
import ru.vsu.parking.parking.repository.UserParkingLotAccessRepository;
import ru.vsu.parking.parking.web.dto.ParkingLayoutElementResponse;
import ru.vsu.parking.parking.web.dto.ParkingLayoutResponse;
import ru.vsu.parking.parking.web.dto.ParkingLevelResponse;
import ru.vsu.parking.parking.web.dto.ParkingLotResponse;
import ru.vsu.parking.parking.web.dto.ParkingSpotResponse;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ParkingLayoutService {
    private final ParkingLotRepository parkingLotRepository;
    private final ParkingLevelRepository parkingLevelRepository;
    private final ParkingSpotRepository parkingSpotRepository;
    private final ParkingLayoutElementRepository parkingLayoutElementRepository;
    private final UserParkingLotAccessRepository userParkingLotAccessRepository;

    @Transactional(readOnly = true)
    public List<ParkingLotResponse> getAvailableParkingLots(UUID userId, boolean parkingAdmin) {
        List<ParkingLot> parkingLots = parkingAdmin
                ? parkingLotRepository.findByActiveTrueOrderByCodeAsc()
                : parkingLotRepository.findAccessibleActiveParkingLots(userId);

        return parkingLots.stream()
                .map(this::toParkingLotResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ParkingLayoutResponse getDefaultLayout(UUID userId, boolean parkingAdmin) {
        List<ParkingLot> parkingLots = parkingAdmin
                ? parkingLotRepository.findByActiveTrueOrderByCodeAsc()
                : parkingLotRepository.findAccessibleActiveParkingLots(userId);
        ParkingLot parkingLot = parkingLots.stream()
                .filter(ParkingLot::isDefaultLot)
                .findFirst()
                .orElseGet(() -> parkingLots.stream()
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("No parking lots available for current user")));

        return toLayoutResponse(parkingLot);
    }

    @Transactional(readOnly = true)
    public ParkingLayoutResponse getLayout(UUID userId, UUID parkingLotId, boolean parkingAdmin) {
        ParkingLot parkingLot = parkingLotRepository.findById(parkingLotId)
                .filter(ParkingLot::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Parking lot not found: " + parkingLotId));

        validateParkingLotAccess(userId, parkingLot.getId(), parkingAdmin);

        return toLayoutResponse(parkingLot);
    }

    private void validateParkingLotAccess(UUID userId, UUID parkingLotId, boolean parkingAdmin) {
        if (parkingAdmin) {
            return;
        }

        if (!userParkingLotAccessRepository.existsByUserIdAndParkingLotId(userId, parkingLotId)) {
            throw new IllegalArgumentException("Parking lot access denied");
        }
    }

    private ParkingLayoutResponse toLayoutResponse(ParkingLot parkingLot) {
        List<ParkingLevelResponse> levels = parkingLevelRepository
                .findByParkingLotIdAndActiveTrueOrderBySortOrderAsc(parkingLot.getId())
                .stream()
                .map(this::toLevelResponse)
                .toList();

        return new ParkingLayoutResponse(
                parkingLot.getId(),
                parkingLot.getCode(),
                parkingLot.getName(),
                parkingLot.getAddress(),
                levels
        );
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

    private ParkingLevelResponse toLevelResponse(ParkingLevel level) {
        List<ParkingSpotResponse> spots = parkingSpotRepository
                .findByParkingLevelIdAndActiveTrueOrderByCodeAsc(level.getId())
                .stream()
                .map(this::toSpotResponse)
                .toList();
        List<ParkingLayoutElementResponse> elements = parkingLayoutElementRepository
                .findByParkingLevelIdAndActiveTrueOrderBySortOrderAscLabelAsc(level.getId())
                .stream()
                .map(this::toLayoutElementResponse)
                .toList();

        return new ParkingLevelResponse(
                level.getId(),
                level.getCode(),
                level.getName(),
                level.getLevelType(),
                level.getSortOrder(),
                level.getSchemeWidth(),
                level.getSchemeHeight(),
                level.getBackgroundImageUrl(),
                level.isActive(),
                spots,
                elements
        );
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

    private ParkingLayoutElementResponse toLayoutElementResponse(ParkingLayoutElement element) {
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
