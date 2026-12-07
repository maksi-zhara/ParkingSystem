package ru.vsu.parking.parking.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.config.properties.ParkingProperties;
import ru.vsu.parking.parking.domain.ParkingSpot;
import ru.vsu.parking.parking.repository.ParkingLevelRepository;
import ru.vsu.parking.parking.repository.ParkingSpotRepository;
import ru.vsu.parking.parking.repository.UserParkingLotAccessRepository;
import ru.vsu.parking.parking.web.dto.ParkingLevelAvailabilityResponse;
import ru.vsu.parking.parking.web.dto.ParkingSpotAvailabilityResponse;
import ru.vsu.parking.parking.web.dto.ParkingSpotAvailabilityStatus;
import ru.vsu.parking.reservation.domain.ReservationStatus;
import ru.vsu.parking.reservation.repository.ReservationRepository;
import ru.vsu.parking.vehicle.domain.Vehicle;
import ru.vsu.parking.vehicle.repository.VehicleRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class ParkingAvailabilityService {

    private static final String INACTIVE_REASON = "Parking spot is inactive";
    private static final String OCCUPIED_REASON = "Parking spot is occupied for selected period";
    private static final String DOES_NOT_FIT_REASON = "Parking spot does not fit selected vehicle dimensions";
    private static final ZoneId DEFAULT_PARKING_ZONE_ID = ZoneId.of("Europe/Moscow");

    private final ParkingLevelRepository parkingLevelRepository;
    private final ParkingSpotRepository parkingSpotRepository;
    private final VehicleRepository vehicleRepository;
    private final ReservationRepository reservationRepository;
    private final UserParkingLotAccessRepository userParkingLotAccessRepository;
    private final LocalTime workingDayStart;
    private final LocalTime workingDayEnd;
    private final ZoneId parkingZoneId;
    private final Clock clock;

    @Autowired
    public ParkingAvailabilityService(
            ParkingLevelRepository parkingLevelRepository,
            ParkingSpotRepository parkingSpotRepository,
            VehicleRepository vehicleRepository,
            ReservationRepository reservationRepository,
            UserParkingLotAccessRepository userParkingLotAccessRepository,
            ParkingProperties parkingProperties
    ) {
        this(
                parkingLevelRepository,
                parkingSpotRepository,
                vehicleRepository,
                reservationRepository,
                userParkingLotAccessRepository,
                parkingProperties.workingHours().start(),
                parkingProperties.workingHours().end(),
                parkingProperties.timeZone(),
                Clock.system(parkingProperties.timeZone())
        );
    }

    ParkingAvailabilityService(
            ParkingLevelRepository parkingLevelRepository,
            ParkingSpotRepository parkingSpotRepository,
            VehicleRepository vehicleRepository,
            ReservationRepository reservationRepository,
            LocalTime workingDayStart,
            LocalTime workingDayEnd
    ) {
        this(
                parkingLevelRepository,
                parkingSpotRepository,
                vehicleRepository,
                reservationRepository,
                null,
                workingDayStart,
                workingDayEnd,
                DEFAULT_PARKING_ZONE_ID,
                Clock.system(DEFAULT_PARKING_ZONE_ID)
        );
    }

    ParkingAvailabilityService(
            ParkingLevelRepository parkingLevelRepository,
            ParkingSpotRepository parkingSpotRepository,
            VehicleRepository vehicleRepository,
            ReservationRepository reservationRepository,
            UserParkingLotAccessRepository userParkingLotAccessRepository,
            LocalTime workingDayStart,
            LocalTime workingDayEnd,
            ZoneId parkingZoneId
    ) {
        this(
                parkingLevelRepository,
                parkingSpotRepository,
                vehicleRepository,
                reservationRepository,
                userParkingLotAccessRepository,
                workingDayStart,
                workingDayEnd,
                parkingZoneId,
                Clock.system(parkingZoneId)
        );
    }

    ParkingAvailabilityService(
            ParkingLevelRepository parkingLevelRepository,
            ParkingSpotRepository parkingSpotRepository,
            VehicleRepository vehicleRepository,
            ReservationRepository reservationRepository,
            UserParkingLotAccessRepository userParkingLotAccessRepository,
            LocalTime workingDayStart,
            LocalTime workingDayEnd,
            ZoneId parkingZoneId,
            Clock clock
    ) {
        if (!workingDayStart.isBefore(workingDayEnd)) {
            throw new IllegalArgumentException("Parking working day start must be before end");
        }
        if (parkingZoneId == null) {
            throw new IllegalArgumentException("Parking time zone must not be null");
        }
        if (clock == null) {
            throw new IllegalArgumentException("Clock must not be null");
        }

        this.parkingLevelRepository = parkingLevelRepository;
        this.parkingSpotRepository = parkingSpotRepository;
        this.vehicleRepository = vehicleRepository;
        this.reservationRepository = reservationRepository;
        this.userParkingLotAccessRepository = userParkingLotAccessRepository;
        this.workingDayStart = workingDayStart;
        this.workingDayEnd = workingDayEnd;
        this.parkingZoneId = parkingZoneId;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ParkingLevelAvailabilityResponse getLevelAvailability(
            UUID userId,
            UUID parkingLevelId,
            UUID vehicleId,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
        return getLevelAvailability(userId, false, parkingLevelId, vehicleId, startsAt, endsAt);
    }

    @Transactional(readOnly = true)
    public ParkingLevelAvailabilityResponse getLevelAvailability(
            UUID userId,
            boolean parkingAdmin,
            UUID parkingLevelId,
            UUID vehicleId,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
        validatePeriod(userId, startsAt, endsAt);

        var parkingLevel = parkingLevelRepository.findByIdAndActiveTrue(parkingLevelId)
                .orElseThrow(() -> new IllegalArgumentException("Parking level not found: " + parkingLevelId));
        if (!parkingAdmin && userParkingLotAccessRepository != null) {
            validateParkingLotAccess(userId, parkingLevel.getParkingLot().getId());
        }

        final Vehicle selectedVehicle;
        if (vehicleId == null) {
            if (!parkingAdmin) {
                throw new IllegalArgumentException("Vehicle is required for availability check");
            }
            selectedVehicle = null;
        } else {
            selectedVehicle = vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId)
                    .orElseThrow(() -> new IllegalArgumentException("Vehicle not found: " + vehicleId));
        }

        Set<UUID> occupiedSpotIds = new HashSet<>(
                reservationRepository.findOccupiedParkingSpotIds(
                        parkingLevelId,
                        ReservationStatus.RESERVED,
                        endsAt,
                        startsAt
                )
        );

        List<ParkingSpotAvailabilityResponse> spots = parkingSpotRepository
                .findByParkingLevelIdOrderByCodeAsc(parkingLevelId)
                .stream()
                .map(spot -> toAvailabilityResponse(spot, selectedVehicle, occupiedSpotIds))
                .toList();

        log.info(
                "Parking level availability requested: userId={}, parkingLevelId={}, vehicleId={}, startsAt={}, endsAt={}, spots={}",
                userId,
                parkingLevelId,
                vehicleId,
                startsAt,
                endsAt,
                spots.size()
        );

        return new ParkingLevelAvailabilityResponse(
                parkingLevelId,
                vehicleId,
                startsAt,
                endsAt,
                spots
        );
    }

    private void validateParkingLotAccess(UUID userId, UUID parkingLotId) {
        if (!userParkingLotAccessRepository.existsByUserIdAndParkingLotId(userId, parkingLotId)) {
            throw new IllegalArgumentException("Parking lot access denied");
        }
    }

    private void validatePeriod(UUID userId, OffsetDateTime startsAt, OffsetDateTime endsAt) {
        if (!startsAt.isBefore(endsAt)) {
            log.warn(
                    "Parking availability rejected: invalid period, userId={}, startsAt={}, endsAt={}",
                    userId,
                    startsAt,
                    endsAt
            );
            throw new IllegalArgumentException("Availability period start must be before end");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        if (!startsAt.isAfter(now)) {
            log.warn(
                    "Parking availability rejected: start is not in the future, userId={}, startsAt={}, now={}",
                    userId,
                    startsAt,
                    now
            );
            throw new IllegalArgumentException("Availability period start must be in the future");
        }

        ZonedDateTime parkingStartsAt = startsAt.atZoneSameInstant(parkingZoneId);
        ZonedDateTime parkingEndsAt = endsAt.atZoneSameInstant(parkingZoneId);
        LocalDate startDate = parkingStartsAt.toLocalDate();
        LocalDate endDate = parkingEndsAt.toLocalDate();
        LocalTime startTime = parkingStartsAt.toLocalTime();
        LocalTime endTime = parkingEndsAt.toLocalTime();

        if (!startDate.equals(endDate)
                || startTime.isBefore(workingDayStart)
                || endTime.isAfter(workingDayEnd)) {
            log.warn(
                    "Parking availability rejected: outside working hours, userId={}, startsAt={}, endsAt={}, parkingStartsAt={}, parkingEndsAt={}, parkingZoneId={}, workingDayStart={}, workingDayEnd={}",
                    userId,
                    startsAt,
                    endsAt,
                    parkingStartsAt,
                    parkingEndsAt,
                    parkingZoneId,
                    workingDayStart,
                    workingDayEnd
            );
            throw new IllegalArgumentException(
                    "Availability period must be within parking working hours: "
                            + workingDayStart
                            + "-"
                            + workingDayEnd
                            + " "
                            + parkingZoneId
            );
        }
    }

    private ParkingSpotAvailabilityResponse toAvailabilityResponse(
            ParkingSpot spot,
            Vehicle vehicle,
            Set<UUID> occupiedSpotIds
    ) {
        ParkingSpotAvailabilityStatus status = getAvailabilityStatus(spot, vehicle, occupiedSpotIds);

        return new ParkingSpotAvailabilityResponse(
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
                spot.isActive(),
                status,
                getReason(status)
        );
    }

    private ParkingSpotAvailabilityStatus getAvailabilityStatus(
            ParkingSpot spot,
            Vehicle vehicle,
            Set<UUID> occupiedSpotIds
    ) {
        if (!spot.isActive()) {
            return ParkingSpotAvailabilityStatus.INACTIVE;
        }

        if (occupiedSpotIds.contains(spot.getId())) {
            return ParkingSpotAvailabilityStatus.OCCUPIED;
        }

        if (vehicle != null && !vehicleFitsSpot(vehicle, spot)) {
            return ParkingSpotAvailabilityStatus.DOES_NOT_FIT;
        }

        return ParkingSpotAvailabilityStatus.AVAILABLE;
    }

    private boolean vehicleFitsSpot(Vehicle vehicle, ParkingSpot spot) {
        return spot.getWidthMeters().compareTo(vehicle.getWidthMeters()) >= 0
                && spot.getLengthMeters().compareTo(vehicle.getLengthMeters()) >= 0;
    }

    private String getReason(ParkingSpotAvailabilityStatus status) {
        return switch (status) {
            case AVAILABLE -> null;
            case INACTIVE -> INACTIVE_REASON;
            case OCCUPIED -> OCCUPIED_REASON;
            case DOES_NOT_FIT -> DOES_NOT_FIT_REASON;
        };
    }
}
