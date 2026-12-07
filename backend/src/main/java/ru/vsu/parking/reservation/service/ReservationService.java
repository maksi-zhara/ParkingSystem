package ru.vsu.parking.reservation.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.config.properties.ParkingProperties;
import ru.vsu.parking.config.properties.ReservationProperties;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.domain.ParkingLot;
import ru.vsu.parking.parking.domain.ParkingSpot;
import ru.vsu.parking.parking.repository.ParkingSpotRepository;
import ru.vsu.parking.parking.repository.UserParkingLotAccessRepository;
import ru.vsu.parking.reservation.domain.Reservation;
import ru.vsu.parking.reservation.domain.ReservationStatus;
import ru.vsu.parking.reservation.repository.ReservationRepository;
import ru.vsu.parking.reservation.web.dto.AdminParkingSpotReservationDetailsResponse;
import ru.vsu.parking.reservation.web.dto.AdminParkingSpotReservationResponse;
import ru.vsu.parking.reservation.web.dto.CancelReservationRequest;
import ru.vsu.parking.reservation.web.dto.CreateReservationRequest;
import ru.vsu.parking.reservation.web.dto.ReservationResponse;
import ru.vsu.parking.reservation.web.dto.UpdateReservationPeriodRequest;
import ru.vsu.parking.reservation.web.dto.UserReservationResponse;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.vehicle.domain.Vehicle;
import ru.vsu.parking.vehicle.repository.VehicleRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ReservationService {

    private static final String RESERVED_PERIOD_CONSTRAINT = "ex_reservations_spot_reserved_period";
    private static final String SPOT_ALREADY_RESERVED_MESSAGE = "Parking spot is already reserved for selected period";
    private static final ZoneId DEFAULT_PARKING_ZONE_ID = ZoneId.of("Europe/Moscow");

    private final ReservationRepository reservationRepository;
    private final VehicleRepository vehicleRepository;
    private final ParkingSpotRepository parkingSpotRepository;
    private final UserParkingLotAccessRepository userParkingLotAccessRepository;
    private final LocalTime workingDayStart;
    private final LocalTime workingDayEnd;
    private final ZoneId parkingZoneId;
    private final int historyLimit;
    private final Clock clock;

    @Autowired
    public ReservationService(
            ReservationRepository reservationRepository,
            VehicleRepository vehicleRepository,
            ParkingSpotRepository parkingSpotRepository,
            UserParkingLotAccessRepository userParkingLotAccessRepository,
            ParkingProperties parkingProperties,
            ReservationProperties reservationProperties
    ) {
        this(
                reservationRepository,
                vehicleRepository,
                parkingSpotRepository,
                userParkingLotAccessRepository,
                parkingProperties.workingHours().start(),
                parkingProperties.workingHours().end(),
                parkingProperties.timeZone(),
                reservationProperties.historyLimit(),
                Clock.system(parkingProperties.timeZone())
        );
    }

    ReservationService(
            ReservationRepository reservationRepository,
            VehicleRepository vehicleRepository,
            ParkingSpotRepository parkingSpotRepository,
            LocalTime workingDayStart,
            LocalTime workingDayEnd
    ) {
        this(
                reservationRepository,
                vehicleRepository,
                parkingSpotRepository,
                null,
                workingDayStart,
                workingDayEnd,
                DEFAULT_PARKING_ZONE_ID,
                10,
                Clock.system(DEFAULT_PARKING_ZONE_ID)
        );
    }

    ReservationService(
            ReservationRepository reservationRepository,
            VehicleRepository vehicleRepository,
            ParkingSpotRepository parkingSpotRepository,
            LocalTime workingDayStart,
            LocalTime workingDayEnd,
            int historyLimit
    ) {
        this(
                reservationRepository,
                vehicleRepository,
                parkingSpotRepository,
                null,
                workingDayStart,
                workingDayEnd,
                DEFAULT_PARKING_ZONE_ID,
                historyLimit,
                Clock.system(DEFAULT_PARKING_ZONE_ID)
        );
    }

    ReservationService(
            ReservationRepository reservationRepository,
            VehicleRepository vehicleRepository,
            ParkingSpotRepository parkingSpotRepository,
            UserParkingLotAccessRepository userParkingLotAccessRepository,
            LocalTime workingDayStart,
            LocalTime workingDayEnd,
            ZoneId parkingZoneId,
            int historyLimit
    ) {
        this(
                reservationRepository,
                vehicleRepository,
                parkingSpotRepository,
                userParkingLotAccessRepository,
                workingDayStart,
                workingDayEnd,
                parkingZoneId,
                historyLimit,
                Clock.system(parkingZoneId)
        );
    }

    ReservationService(
            ReservationRepository reservationRepository,
            VehicleRepository vehicleRepository,
            ParkingSpotRepository parkingSpotRepository,
            UserParkingLotAccessRepository userParkingLotAccessRepository,
            LocalTime workingDayStart,
            LocalTime workingDayEnd,
            ZoneId parkingZoneId,
            int historyLimit,
            Clock clock
    ) {
        if (!workingDayStart.isBefore(workingDayEnd)) {
            throw new IllegalArgumentException("Parking working day start must be before end");
        }
        if (parkingZoneId == null) {
            throw new IllegalArgumentException("Parking time zone must not be null");
        }
        if (historyLimit <= 0) {
            throw new IllegalArgumentException("Reservation history limit must be positive");
        }
        if (clock == null) {
            throw new IllegalArgumentException("Clock must not be null");
        }

        this.reservationRepository = reservationRepository;
        this.vehicleRepository = vehicleRepository;
        this.parkingSpotRepository = parkingSpotRepository;
        this.userParkingLotAccessRepository = userParkingLotAccessRepository;
        this.workingDayStart = workingDayStart;
        this.workingDayEnd = workingDayEnd;
        this.parkingZoneId = parkingZoneId;
        this.historyLimit = historyLimit;
        this.clock = clock;
    }

    @Transactional
    public List<UserReservationResponse> getCurrentUserActiveReservations(UUID userId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        expirePastReservations(userId, now);

        List<UserReservationResponse> reservations = reservationRepository
                .findByUserIdAndStatusAndEndsAtAfterOrderByStartsAtAsc(
                        userId,
                        ReservationStatus.RESERVED,
                        now
                )
                .stream()
                .map(this::toUserReservationResponse)
                .toList();

        log.info("Active reservations requested: userId={}, count={}", userId, reservations.size());

        return reservations;
    }

    @Transactional
    public List<UserReservationResponse> getCurrentUserReservationHistory(UUID userId) {
        expirePastReservations(userId, OffsetDateTime.now(clock));

        List<UserReservationResponse> reservations = reservationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, historyLimit))
                .stream()
                .map(this::toUserReservationResponse)
                .toList();

        log.info(
                "Reservation history requested: userId={}, limit={}, count={}",
                userId,
                historyLimit,
                reservations.size()
        );

        return reservations;
    }

    @Transactional
    public ReservationResponse createReservation(UUID userId, CreateReservationRequest request) {
        return createReservation(userId, false, request);
    }

    @Transactional
    public ReservationResponse createReservation(UUID userId, boolean parkingAdmin, CreateReservationRequest request) {
        validatePeriod(userId, request.startsAt(), request.endsAt());
        validateReservationStartsInFuture(userId, request.startsAt());

        Vehicle vehicle = vehicleRepository.findByIdAndUserIdAndActiveTrue(request.vehicleId(), userId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found: " + request.vehicleId()));

        ParkingSpot parkingSpot = parkingSpotRepository.findByIdAndActiveTrue(request.parkingSpotId())
                .orElseThrow(() -> new IllegalArgumentException("Parking spot not found: " + request.parkingSpotId()));

        validateParkingLotAccess(userId, parkingAdmin, parkingSpot);
        validateVehicleFitsParkingSpot(userId, vehicle, parkingSpot);
        validateNoOverlappingReservation(userId, request);

        Reservation reservation = createReservationEntity(request, vehicle, parkingSpot);

        try {
            Reservation savedReservation = reservationRepository.saveAndFlush(reservation);

            log.info(
                    "Reservation created: userId={}, reservationId={}, vehicleId={}, parkingSpotId={}, startsAt={}, endsAt={}",
                    userId,
                    savedReservation.getId(),
                    vehicle.getId(),
                    parkingSpot.getId(),
                    savedReservation.getStartsAt(),
                    savedReservation.getEndsAt()
            );

            return toReservationResponse(savedReservation);
        } catch (DataIntegrityViolationException exception) {
            if (isReservedPeriodConstraintViolation(exception)) {
                log.warn(
                        "Reservation rejected by database constraint: userId={}, vehicleId={}, parkingSpotId={}, startsAt={}, endsAt={}",
                        userId,
                        vehicle.getId(),
                        parkingSpot.getId(),
                        request.startsAt(),
                        request.endsAt()
                );
                throw new ReservationConflictException(SPOT_ALREADY_RESERVED_MESSAGE);
            }

            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public AdminParkingSpotReservationDetailsResponse getAdminParkingSpotReservationDetails(
            UUID adminUserId,
            UUID parkingSpotId,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
        validatePeriod(adminUserId, startsAt, endsAt);
        validateReservationStartsInFuture(adminUserId, startsAt);

        ParkingSpot parkingSpot = parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId)
                .orElseThrow(() -> new IllegalArgumentException("Parking spot not found: " + parkingSpotId));

        AdminParkingSpotReservationResponse reservation = reservationRepository
                .findFirstByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThanOrderByStartsAtAsc(
                        parkingSpotId,
                        ReservationStatus.RESERVED,
                        endsAt,
                        startsAt
                )
                .map(this::toAdminParkingSpotReservationResponse)
                .orElse(null);

        log.info(
                "Admin parking spot reservation details requested: adminUserId={}, parkingSpotId={}, startsAt={}, endsAt={}, hasReservation={}",
                adminUserId,
                parkingSpot.getId(),
                startsAt,
                endsAt,
                reservation != null
        );

        return new AdminParkingSpotReservationDetailsResponse(
                parkingSpot.getId(),
                startsAt,
                endsAt,
                reservation
        );
    }

    @Transactional
    public ReservationResponse cancelReservation(
            UUID userId,
            UUID reservationId,
            CancelReservationRequest request
    ) {
        expirePastReservations(userId, OffsetDateTime.now(clock));

        Reservation reservation = findCurrentUserReservedReservation(userId, reservationId);
        OffsetDateTime now = OffsetDateTime.now(clock);

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancelledAt(now);
        reservation.setCancelReason(request.cancelReason());
        reservation.setUpdatedAt(now);

        Reservation savedReservation = reservationRepository.save(reservation);

        log.info(
                "Reservation cancelled: userId={}, reservationId={}, parkingSpotId={}, cancelReason={}",
                userId,
                savedReservation.getId(),
                savedReservation.getParkingSpot().getId(),
                savedReservation.getCancelReason()
        );

        return toReservationResponse(savedReservation);
    }

    @Transactional
    public ReservationResponse updateReservationPeriod(
            UUID userId,
            UUID reservationId,
            UpdateReservationPeriodRequest request
    ) {
        return updateReservationPeriod(userId, false, reservationId, request);
    }

    @Transactional
    public ReservationResponse updateReservationPeriod(
            UUID userId,
            boolean parkingAdmin,
            UUID reservationId,
            UpdateReservationPeriodRequest request
    ) {
        validatePeriod(userId, request.startsAt(), request.endsAt());
        OffsetDateTime now = OffsetDateTime.now(clock);
        expirePastReservations(userId, now);

        Reservation reservation = findCurrentUserReservedReservation(userId, reservationId);
        validateReservationUpdatePeriodIsNotExpired(userId, reservation, request, now);
        validateParkingLotAccess(userId, parkingAdmin, reservation.getParkingSpot());
        validateNoOverlappingReservationExcludingCurrent(userId, reservation, request);

        OffsetDateTime oldStartsAt = reservation.getStartsAt();
        OffsetDateTime oldEndsAt = reservation.getEndsAt();

        reservation.setStartsAt(request.startsAt());
        reservation.setEndsAt(request.endsAt());
        reservation.setUpdatedAt(OffsetDateTime.now(clock));

        try {
            Reservation savedReservation = reservationRepository.saveAndFlush(reservation);

            log.info(
                    "Reservation period updated: userId={}, reservationId={}, parkingSpotId={}, oldStartsAt={}, oldEndsAt={}, newStartsAt={}, newEndsAt={}",
                    userId,
                    savedReservation.getId(),
                    savedReservation.getParkingSpot().getId(),
                    oldStartsAt,
                    oldEndsAt,
                    savedReservation.getStartsAt(),
                    savedReservation.getEndsAt()
            );

            return toReservationResponse(savedReservation);
        } catch (DataIntegrityViolationException exception) {
            if (isReservedPeriodConstraintViolation(exception)) {
                log.warn(
                        "Reservation period update rejected by database constraint: userId={}, reservationId={}, parkingSpotId={}, startsAt={}, endsAt={}",
                        userId,
                        reservationId,
                        reservation.getParkingSpot().getId(),
                        request.startsAt(),
                        request.endsAt()
                );
                throw new ReservationConflictException(SPOT_ALREADY_RESERVED_MESSAGE);
            }

            throw exception;
        }
    }

    private void validatePeriod(UUID userId, OffsetDateTime startsAt, OffsetDateTime endsAt) {
        if (!startsAt.isBefore(endsAt)) {
            log.warn(
                    "Reservation rejected: invalid period, userId={}, startsAt={}, endsAt={}",
                    userId,
                    startsAt,
                    endsAt
            );
            throw new IllegalArgumentException("Reservation start must be before end");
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
                    "Reservation rejected: outside working hours, userId={}, startsAt={}, endsAt={}, parkingStartsAt={}, parkingEndsAt={}, parkingZoneId={}, workingDayStart={}, workingDayEnd={}",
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
                    "Reservation period must be within parking working hours: "
                            + workingDayStart
                            + "-"
                            + workingDayEnd
                            + " "
                            + parkingZoneId
            );
        }
    }

    private void validateReservationStartsInFuture(UUID userId, OffsetDateTime startsAt) {
        OffsetDateTime now = OffsetDateTime.now(clock);

        if (!startsAt.isAfter(now)) {
            log.warn(
                    "Reservation rejected: start is not in the future, userId={}, startsAt={}, now={}",
                    userId,
                    startsAt,
                    now
            );
            throw new IllegalArgumentException("Reservation start must be in the future");
        }
    }

    private void validateReservationUpdatePeriodIsNotExpired(
            UUID userId,
            Reservation reservation,
            UpdateReservationPeriodRequest request,
            OffsetDateTime now
    ) {
        boolean startChanged = !request.startsAt().isEqual(reservation.getStartsAt());

        if (startChanged && !request.startsAt().isAfter(now)) {
            log.warn(
                    "Reservation period update rejected: changed start is not in the future, userId={}, reservationId={}, oldStartsAt={}, newStartsAt={}, now={}",
                    userId,
                    reservation.getId(),
                    reservation.getStartsAt(),
                    request.startsAt(),
                    now
            );
            throw new IllegalArgumentException("Reservation start must be in the future");
        }

        if (!request.endsAt().isAfter(now)) {
            log.warn(
                    "Reservation period update rejected: end is not in the future, userId={}, reservationId={}, endsAt={}, now={}",
                    userId,
                    reservation.getId(),
                    request.endsAt(),
                    now
            );
            throw new IllegalArgumentException("Reservation end must be in the future");
        }
    }

    private void validateVehicleFitsParkingSpot(UUID userId, Vehicle vehicle, ParkingSpot parkingSpot) {
        boolean tooNarrow = parkingSpot.getWidthMeters().compareTo(vehicle.getWidthMeters()) < 0;
        boolean tooShort = parkingSpot.getLengthMeters().compareTo(vehicle.getLengthMeters()) < 0;

        if (tooNarrow || tooShort) {
            log.warn(
                    "Reservation rejected: vehicle does not fit parking spot, userId={}, vehicleId={}, parkingSpotId={}, vehicleWidth={}, vehicleLength={}, spotWidth={}, spotLength={}",
                    userId,
                    vehicle.getId(),
                    parkingSpot.getId(),
                    vehicle.getWidthMeters(),
                    vehicle.getLengthMeters(),
                    parkingSpot.getWidthMeters(),
                    parkingSpot.getLengthMeters()
            );
            throw new IllegalArgumentException("Parking spot does not fit selected vehicle dimensions");
        }
    }

    private void validateParkingLotAccess(UUID userId, boolean parkingAdmin, ParkingSpot parkingSpot) {
        if (parkingAdmin || userParkingLotAccessRepository == null) {
            return;
        }

        UUID parkingLotId = parkingSpot.getParkingLevel().getParkingLot().getId();
        if (!userParkingLotAccessRepository.existsByUserIdAndParkingLotId(userId, parkingLotId)) {
            throw new IllegalArgumentException("Parking lot access denied");
        }
    }

    private void validateNoOverlappingReservation(UUID userId, CreateReservationRequest request) {
        boolean hasOverlap = reservationRepository
                .existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                        request.parkingSpotId(),
                        ReservationStatus.RESERVED,
                        request.endsAt(),
                        request.startsAt()
                );

        if (hasOverlap) {
            log.warn(
                    "Reservation rejected: overlapping reservation exists, userId={}, parkingSpotId={}, startsAt={}, endsAt={}",
                    userId,
                    request.parkingSpotId(),
                    request.startsAt(),
                    request.endsAt()
            );
            throw new ReservationConflictException(SPOT_ALREADY_RESERVED_MESSAGE);
        }
    }

    private void validateNoOverlappingReservationExcludingCurrent(
            UUID userId,
            Reservation reservation,
            UpdateReservationPeriodRequest request
    ) {
        boolean hasOverlap = reservationRepository.existsOverlappingReservationExcludingId(
                reservation.getParkingSpot().getId(),
                ReservationStatus.RESERVED,
                reservation.getId(),
                request.endsAt(),
                request.startsAt()
        );

        if (hasOverlap) {
            log.warn(
                    "Reservation period update rejected: overlapping reservation exists, userId={}, reservationId={}, parkingSpotId={}, startsAt={}, endsAt={}",
                    userId,
                    reservation.getId(),
                    reservation.getParkingSpot().getId(),
                    request.startsAt(),
                    request.endsAt()
            );
            throw new ReservationConflictException(SPOT_ALREADY_RESERVED_MESSAGE);
        }
    }

    private Reservation findCurrentUserReservedReservation(UUID userId, UUID reservationId) {
        return reservationRepository.findByIdAndUserIdAndStatus(
                        reservationId,
                        userId,
                        ReservationStatus.RESERVED
                )
                .orElseThrow(() -> new IllegalArgumentException("Active reservation not found: " + reservationId));
    }

    private void expirePastReservations(UUID userId, OffsetDateTime now) {
        List<Reservation> reservations = reservationRepository.findByUserIdAndStatusAndEndsAtLessThanEqual(
                userId,
                ReservationStatus.RESERVED,
                now
        );

        if (reservations.isEmpty()) {
            return;
        }

        reservations.forEach(reservation -> {
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservation.setUpdatedAt(now);
        });
        reservationRepository.saveAll(reservations);

        log.info(
                "Past reservations expired: userId={}, count={}, checkedAt={}",
                userId,
                reservations.size(),
                now
        );
    }

    private Reservation createReservationEntity(
            CreateReservationRequest request,
            Vehicle vehicle,
            ParkingSpot parkingSpot
    ) {
        OffsetDateTime now = OffsetDateTime.now(clock);

        Reservation reservation = new Reservation();
        reservation.setId(UUID.randomUUID());
        reservation.setUser(vehicle.getUser());
        reservation.setVehicle(vehicle);
        reservation.setParkingSpot(parkingSpot);
        reservation.setStartsAt(request.startsAt());
        reservation.setEndsAt(request.endsAt());
        reservation.setStatus(ReservationStatus.RESERVED);
        reservation.setCreatedByUser(vehicle.getUser());
        reservation.setCreatedAt(now);
        reservation.setUpdatedAt(now);
        return reservation;
    }

    private boolean isReservedPeriodConstraintViolation(DataIntegrityViolationException exception) {
        String exceptionMessage = exception.getMessage();
        Throwable mostSpecificCause = exception.getMostSpecificCause();
        String causeMessage = mostSpecificCause == null ? null : mostSpecificCause.getMessage();

        return containsConstraintName(exceptionMessage) || containsConstraintName(causeMessage);
    }

    private boolean containsConstraintName(String message) {
        return message != null && message.contains(RESERVED_PERIOD_CONSTRAINT);
    }

    private ReservationResponse toReservationResponse(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getUser().getId(),
                reservation.getVehicle().getId(),
                reservation.getParkingSpot().getId(),
                reservation.getStartsAt(),
                reservation.getEndsAt(),
                reservation.getStatus(),
                reservation.getCancelledAt(),
                reservation.getCancelReason(),
                reservation.getCreatedAt()
        );
    }

    private UserReservationResponse toUserReservationResponse(Reservation reservation) {
        Vehicle vehicle = reservation.getVehicle();
        ParkingSpot parkingSpot = reservation.getParkingSpot();
        ParkingLevel parkingLevel = parkingSpot.getParkingLevel();
        ParkingLot parkingLot = parkingLevel.getParkingLot();

        return new UserReservationResponse(
                reservation.getId(),
                reservation.getStatus(),
                reservation.getStartsAt(),
                reservation.getEndsAt(),
                reservation.getCancelledAt(),
                reservation.getCancelReason(),
                reservation.getCreatedAt(),
                vehicle.getId(),
                vehicle.getLicensePlate(),
                vehicle.getBrand(),
                vehicle.getModel(),
                parkingSpot.getId(),
                parkingSpot.getCode(),
                parkingLot.getId(),
                parkingLot.getCode(),
                parkingLot.getName(),
                parkingLevel.getId(),
                parkingLevel.getCode()
        );
    }

    private AdminParkingSpotReservationResponse toAdminParkingSpotReservationResponse(Reservation reservation) {
        User user = reservation.getUser();
        Vehicle vehicle = reservation.getVehicle();
        ParkingSpot parkingSpot = reservation.getParkingSpot();

        return new AdminParkingSpotReservationResponse(
                reservation.getId(),
                reservation.getStatus(),
                reservation.getStartsAt(),
                reservation.getEndsAt(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                vehicle.getId(),
                vehicle.getLicensePlate(),
                parkingSpot.getId(),
                parkingSpot.getCode(),
                parkingSpot.getParkingLevel().getId(),
                parkingSpot.getParkingLevel().getCode()
        );
    }
}
