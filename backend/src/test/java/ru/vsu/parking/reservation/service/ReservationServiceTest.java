package ru.vsu.parking.reservation.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.domain.ParkingLot;
import ru.vsu.parking.parking.domain.ParkingSpot;
import ru.vsu.parking.parking.domain.PlacementType;
import ru.vsu.parking.parking.domain.SpotType;
import ru.vsu.parking.parking.repository.ParkingSpotRepository;
import ru.vsu.parking.parking.repository.UserParkingLotAccessRepository;
import ru.vsu.parking.reservation.domain.Reservation;
import ru.vsu.parking.reservation.domain.ReservationStatus;
import ru.vsu.parking.reservation.repository.ReservationRepository;
import ru.vsu.parking.reservation.web.dto.AdminParkingSpotReservationDetailsResponse;
import ru.vsu.parking.reservation.web.dto.CancelReservationRequest;
import ru.vsu.parking.reservation.web.dto.CreateReservationRequest;
import ru.vsu.parking.reservation.web.dto.ReservationResponse;
import ru.vsu.parking.reservation.web.dto.UpdateReservationPeriodRequest;
import ru.vsu.parking.reservation.web.dto.UserReservationResponse;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.vehicle.domain.Vehicle;
import ru.vsu.parking.vehicle.repository.VehicleRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ReservationServiceTest {

    private static final OffsetDateTime STARTS_AT = OffsetDateTime.parse("2026-05-25T09:00:00+03:00");
    private static final OffsetDateTime ENDS_AT = OffsetDateTime.parse("2026-05-25T12:00:00+03:00");
    private static final ZoneId PARKING_ZONE_ID = ZoneId.of("Europe/Moscow");
    private static final Clock CLOCK = Clock.fixed(
            OffsetDateTime.parse("2026-05-24T10:00:00+03:00").toInstant(),
            PARKING_ZONE_ID
    );

    private final ReservationRepository reservationRepository = mock(ReservationRepository.class);
    private final VehicleRepository vehicleRepository = mock(VehicleRepository.class);
    private final ParkingSpotRepository parkingSpotRepository = mock(ParkingSpotRepository.class);
    private final ReservationService service = new ReservationService(
            reservationRepository,
            vehicleRepository,
            parkingSpotRepository,
            null,
            LocalTime.parse("08:00"),
            LocalTime.parse("20:00"),
            PARKING_ZONE_ID,
            10,
            CLOCK
    );

    @Test
    void getCurrentUserActiveReservationsReturnsReservedReservations() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation firstReservation = createReservation(UUID.randomUUID(), user);
        Reservation secondReservation = createReservation(UUID.randomUUID(), user);
        secondReservation.getVehicle().setLicensePlate("B222BB36");
        secondReservation.getParkingSpot().setCode("A02");

        when(reservationRepository.findByUserIdAndStatusAndEndsAtAfterOrderByStartsAtAsc(
                eq(userId),
                eq(ReservationStatus.RESERVED),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(firstReservation, secondReservation));

        List<UserReservationResponse> response = service.getCurrentUserActiveReservations(userId);

        assertThat(response).hasSize(2);
        assertThat(response)
                .extracting(UserReservationResponse::vehicleLicensePlate)
                .containsExactly("A111AA36", "B222BB36");
        assertThat(response)
                .extracting(UserReservationResponse::parkingSpotCode)
                .containsExactly("A01", "A02");
        assertThat(response)
                .extracting(UserReservationResponse::parkingLotName)
                .containsExactly("Parking lot", "Parking lot");
        assertThat(response)
                .extracting(UserReservationResponse::parkingLevelCode)
                .containsExactly("GROUND", "GROUND");
    }

    @Test
    void getCurrentUserActiveReservationsExpiresPastReservedReservationsBeforeReturningActiveOnes() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation pastReservation = createReservation(UUID.randomUUID(), user);
        Reservation futureReservation = createReservation(UUID.randomUUID(), user);
        OffsetDateTime oldUpdatedAt = pastReservation.getUpdatedAt();

        pastReservation.setStartsAt(OffsetDateTime.now(CLOCK).minusDays(2));
        pastReservation.setEndsAt(OffsetDateTime.now(CLOCK).minusDays(2).plusHours(1));
        futureReservation.setStartsAt(OffsetDateTime.now(CLOCK).plusDays(1));
        futureReservation.setEndsAt(OffsetDateTime.now(CLOCK).plusDays(1).plusHours(1));
        futureReservation.getParkingSpot().setCode("A03");

        when(reservationRepository.findByUserIdAndStatusAndEndsAtLessThanEqual(
                eq(userId),
                eq(ReservationStatus.RESERVED),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(pastReservation));
        when(reservationRepository.findByUserIdAndStatusAndEndsAtAfterOrderByStartsAtAsc(
                eq(userId),
                eq(ReservationStatus.RESERVED),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(futureReservation));

        List<UserReservationResponse> response = service.getCurrentUserActiveReservations(userId);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).parkingSpotCode()).isEqualTo("A03");
        assertThat(pastReservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(pastReservation.getUpdatedAt()).isAfter(oldUpdatedAt);

        verify(reservationRepository).saveAll(List.of(pastReservation));
    }

    @Test
    void getCurrentUserReservationHistoryUsesConfiguredLimit() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation cancelledReservation = createReservation(UUID.randomUUID(), user);
        cancelledReservation.setStatus(ReservationStatus.CANCELLED);
        cancelledReservation.setCancelledAt(OffsetDateTime.now(CLOCK).minusHours(1));
        cancelledReservation.setCancelReason("No longer needed");
        ReservationService serviceWithLimit = new ReservationService(
                reservationRepository,
                vehicleRepository,
                parkingSpotRepository,
                null,
                LocalTime.parse("08:00"),
                LocalTime.parse("20:00"),
                PARKING_ZONE_ID,
                2,
                CLOCK
        );

        when(reservationRepository.findByUserIdOrderByCreatedAtDesc(
                userId,
                PageRequest.of(0, 2)
        )).thenReturn(List.of(cancelledReservation));

        List<UserReservationResponse> response = serviceWithLimit.getCurrentUserReservationHistory(userId);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(response.get(0).cancelReason()).isEqualTo("No longer needed");
        assertThat(response.get(0).parkingSpotCode()).isEqualTo("A01");

        verify(reservationRepository).findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 2));
    }

    @Test
    void getCurrentUserReservationHistoryExpiresPastReservedReservationsBeforeLoadingHistory() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation pastReservation = createReservation(UUID.randomUUID(), user);
        pastReservation.setStartsAt(OffsetDateTime.now(CLOCK).minusDays(1));
        pastReservation.setEndsAt(OffsetDateTime.now(CLOCK).minusDays(1).plusHours(1));

        when(reservationRepository.findByUserIdAndStatusAndEndsAtLessThanEqual(
                eq(userId),
                eq(ReservationStatus.RESERVED),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(pastReservation));
        when(reservationRepository.findByUserIdOrderByCreatedAtDesc(
                userId,
                PageRequest.of(0, 10)
        )).thenReturn(List.of(pastReservation));

        List<UserReservationResponse> response = service.getCurrentUserReservationHistory(userId);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).status()).isEqualTo(ReservationStatus.EXPIRED);
        verify(reservationRepository).saveAll(List.of(pastReservation));
    }

    @Test
    void createReservationSavesReservedReservation() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user);
        ParkingSpot parkingSpot = createParkingSpot(parkingSpotId);

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(parkingSpot));
        when(reservationRepository.existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                parkingSpotId,
                ReservationStatus.RESERVED,
                ENDS_AT,
                STARTS_AT
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = service.createReservation(
                userId,
                new CreateReservationRequest(vehicleId, parkingSpotId, STARTS_AT, ENDS_AT)
        );

        assertThat(response.id()).isNotNull();
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.vehicleId()).isEqualTo(vehicleId);
        assertThat(response.parkingSpotId()).isEqualTo(parkingSpotId);
        assertThat(response.startsAt()).isEqualTo(STARTS_AT);
        assertThat(response.endsAt()).isEqualTo(ENDS_AT);
        assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);
        assertThat(response.createdAt()).isNotNull();

        verify(reservationRepository).saveAndFlush(argThat(reservation ->
                reservation.getId() != null
                        && reservation.getUser() == user
                        && reservation.getVehicle() == vehicle
                        && reservation.getParkingSpot() == parkingSpot
                        && reservation.getStartsAt().equals(STARTS_AT)
                        && reservation.getEndsAt().equals(ENDS_AT)
                        && reservation.getStatus() == ReservationStatus.RESERVED
                        && reservation.getCreatedByUser() == user
                        && reservation.getCreatedAt() != null
                        && reservation.getUpdatedAt() != null
        ));
    }

    @Test
    void createReservationAcceptsUtcInstantInsideParkingTimeZoneWorkingHours() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        OffsetDateTime startsAtUtc = OffsetDateTime.parse("2026-05-29T07:00:00Z");
        OffsetDateTime endsAtUtc = OffsetDateTime.parse("2026-05-29T09:00:00Z");
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user);
        ParkingSpot parkingSpot = createParkingSpot(parkingSpotId);

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(parkingSpot));
        when(reservationRepository.existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                parkingSpotId,
                ReservationStatus.RESERVED,
                endsAtUtc,
                startsAtUtc
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = service.createReservation(
                userId,
                new CreateReservationRequest(vehicleId, parkingSpotId, startsAtUtc, endsAtUtc)
        );

        assertThat(response.startsAt()).isEqualTo(startsAtUtc);
        assertThat(response.endsAt()).isEqualTo(endsAtUtc);
        assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);
    }

    @Test
    void createReservationThrowsWhenVehicleDoesNotBelongToUserOrInactive() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.empty());

        CreateReservationRequest request = new CreateReservationRequest(
                vehicleId,
                parkingSpotId,
                STARTS_AT,
                ENDS_AT
        );

        assertThatThrownBy(() -> service.createReservation(userId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Vehicle not found");

        verify(parkingSpotRepository, never()).findByIdAndActiveTrue(any());
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservationThrowsWhenParkingSpotIsInactiveOrMissing() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        User user = createUser(userId);

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(createVehicle(vehicleId, user)));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.empty());

        CreateReservationRequest request = new CreateReservationRequest(
                vehicleId,
                parkingSpotId,
                STARTS_AT,
                ENDS_AT
        );

        assertThatThrownBy(() -> service.createReservation(userId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parking spot not found");

        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservationThrowsWhenParkingSpotDoesNotFitVehicle() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user);
        ParkingSpot parkingSpot = createParkingSpot(parkingSpotId);
        parkingSpot.setWidthMeters(new BigDecimal("1.700"));

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(parkingSpot));

        CreateReservationRequest request = new CreateReservationRequest(
                vehicleId,
                parkingSpotId,
                STARTS_AT,
                ENDS_AT
        );

        assertThatThrownBy(() -> service.createReservation(userId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not fit");

        verify(reservationRepository, never())
                .existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(any(), any(), any(), any());
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservationThrowsWhenPeriodIsInvalid() {
        UUID userId = UUID.randomUUID();

        CreateReservationRequest request = new CreateReservationRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                STARTS_AT,
                STARTS_AT
        );

        assertThatThrownBy(() -> service.createReservation(userId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("start must be before end");

        verify(vehicleRepository, never()).findByIdAndUserIdAndActiveTrue(any(), any());
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservationThrowsWhenPeriodIsOutsideWorkingHours() {
        UUID userId = UUID.randomUUID();

        CreateReservationRequest request = new CreateReservationRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-05-25T07:30:00+03:00"),
                OffsetDateTime.parse("2026-05-25T09:00:00+03:00")
        );

        assertThatThrownBy(() -> service.createReservation(userId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("working hours");

        verify(vehicleRepository, never()).findByIdAndUserIdAndActiveTrue(any(), any());
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservationThrowsWhenPeriodStartsInPast() {
        UUID userId = UUID.randomUUID();

        CreateReservationRequest request = new CreateReservationRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-05-24T09:00:00+03:00"),
                OffsetDateTime.parse("2026-05-24T12:00:00+03:00")
        );

        assertThatThrownBy(() -> service.createReservation(userId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("future");

        verify(vehicleRepository, never()).findByIdAndUserIdAndActiveTrue(any(), any());
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservationThrowsConflictWhenOverlappingReservationAlreadyExists() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        User user = createUser(userId);

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(createVehicle(vehicleId, user)));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(createParkingSpot(parkingSpotId)));
        when(reservationRepository.existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                parkingSpotId,
                ReservationStatus.RESERVED,
                ENDS_AT,
                STARTS_AT
        )).thenReturn(true);

        CreateReservationRequest request = new CreateReservationRequest(
                vehicleId,
                parkingSpotId,
                STARTS_AT,
                ENDS_AT
        );

        assertThatThrownBy(() -> service.createReservation(userId, request))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("already reserved");

        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservationConvertsDatabaseOverlapConstraintToConflict() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        User user = createUser(userId);

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(createVehicle(vehicleId, user)));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(createParkingSpot(parkingSpotId)));
        when(reservationRepository.existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                parkingSpotId,
                ReservationStatus.RESERVED,
                ENDS_AT,
                STARTS_AT
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenThrow(new DataIntegrityViolationException("constraint ex_reservations_spot_reserved_period"));

        CreateReservationRequest request = new CreateReservationRequest(
                vehicleId,
                parkingSpotId,
                STARTS_AT,
                ENDS_AT
        );

        assertThatThrownBy(() -> service.createReservation(userId, request))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("already reserved");
    }

    @Test
    void createReservationAllowsAdjacentPeriodWhenOverlapRepositoryReportsNoConflict() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        OffsetDateTime adjacentStartsAt = ENDS_AT;
        OffsetDateTime adjacentEndsAt = OffsetDateTime.parse("2026-05-25T14:00:00+03:00");
        User user = createUser(userId);

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(createVehicle(vehicleId, user)));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(createParkingSpot(parkingSpotId)));
        when(reservationRepository.existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                parkingSpotId,
                ReservationStatus.RESERVED,
                adjacentEndsAt,
                adjacentStartsAt
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = service.createReservation(
                userId,
                new CreateReservationRequest(vehicleId, parkingSpotId, adjacentStartsAt, adjacentEndsAt)
        );

        assertThat(response.startsAt()).isEqualTo(adjacentStartsAt);
        assertThat(response.endsAt()).isEqualTo(adjacentEndsAt);
        assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);

        verify(reservationRepository).existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                parkingSpotId,
                ReservationStatus.RESERVED,
                adjacentEndsAt,
                adjacentStartsAt
        );
    }

    @Test
    void createReservationRejectsRegularUserWithoutParkingLotAccessBeforeOverlapCheck() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingLotId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        UserParkingLotAccessRepository accessRepository = mock(UserParkingLotAccessRepository.class);
        ReservationService serviceWithAccess = createServiceWithParkingLotAccess(accessRepository);
        User user = createUser(userId);

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(createVehicle(vehicleId, user)));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(createParkingSpot(parkingSpotId, parkingLotId)));
        when(accessRepository.existsByUserIdAndParkingLotId(userId, parkingLotId)).thenReturn(false);

        assertThatThrownBy(() -> serviceWithAccess.createReservation(
                userId,
                new CreateReservationRequest(vehicleId, parkingSpotId, STARTS_AT, ENDS_AT)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parking lot access denied");

        verify(reservationRepository, never())
                .existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(any(), any(), any(), any());
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservationAllowsParkingAdminToBypassParkingLotAccessCheck() {
        UUID adminId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UUID parkingLotId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        UserParkingLotAccessRepository accessRepository = mock(UserParkingLotAccessRepository.class);
        ReservationService serviceWithAccess = createServiceWithParkingLotAccess(accessRepository);
        User admin = createUser(adminId);

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, adminId))
                .thenReturn(Optional.of(createVehicle(vehicleId, admin)));
        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(createParkingSpot(parkingSpotId, parkingLotId)));
        when(reservationRepository.existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                parkingSpotId,
                ReservationStatus.RESERVED,
                ENDS_AT,
                STARTS_AT
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = serviceWithAccess.createReservation(
                adminId,
                true,
                new CreateReservationRequest(vehicleId, parkingSpotId, STARTS_AT, ENDS_AT)
        );

        assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);
        verify(accessRepository, never()).existsByUserIdAndParkingLotId(any(), any());
    }

    @Test
    void getAdminParkingSpotReservationDetailsReturnsOverlappingReservation() {
        UUID adminId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        ParkingSpot parkingSpot = createParkingSpot(parkingSpotId);
        Reservation reservation = createReservation(reservationId, user);
        reservation.setParkingSpot(parkingSpot);

        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(parkingSpot));
        when(reservationRepository.findFirstByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThanOrderByStartsAtAsc(
                parkingSpotId,
                ReservationStatus.RESERVED,
                ENDS_AT,
                STARTS_AT
        )).thenReturn(Optional.of(reservation));

        AdminParkingSpotReservationDetailsResponse response = service.getAdminParkingSpotReservationDetails(
                adminId,
                parkingSpotId,
                STARTS_AT,
                ENDS_AT
        );

        assertThat(response.parkingSpotId()).isEqualTo(parkingSpotId);
        assertThat(response.startsAt()).isEqualTo(STARTS_AT);
        assertThat(response.endsAt()).isEqualTo(ENDS_AT);
        assertThat(response.reservation()).isNotNull();
        assertThat(response.reservation().reservationId()).isEqualTo(reservationId);
        assertThat(response.reservation().userId()).isEqualTo(userId);
        assertThat(response.reservation().userFullName()).isEqualTo("Teacher");
        assertThat(response.reservation().userEmail()).isEqualTo("teacher@vsu.ru");
        assertThat(response.reservation().vehicleLicensePlate()).isEqualTo("A111AA36");
        assertThat(response.reservation().parkingSpotCode()).isEqualTo("A01");
    }

    @Test
    void getAdminParkingSpotReservationDetailsReturnsNullReservationWhenSpotIsFree() {
        UUID adminId = UUID.randomUUID();
        UUID parkingSpotId = UUID.randomUUID();
        ParkingSpot parkingSpot = createParkingSpot(parkingSpotId);

        when(parkingSpotRepository.findByIdAndActiveTrue(parkingSpotId))
                .thenReturn(Optional.of(parkingSpot));
        when(reservationRepository.findFirstByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThanOrderByStartsAtAsc(
                parkingSpotId,
                ReservationStatus.RESERVED,
                ENDS_AT,
                STARTS_AT
        )).thenReturn(Optional.empty());

        AdminParkingSpotReservationDetailsResponse response = service.getAdminParkingSpotReservationDetails(
                adminId,
                parkingSpotId,
                STARTS_AT,
                ENDS_AT
        );

        assertThat(response.parkingSpotId()).isEqualTo(parkingSpotId);
        assertThat(response.reservation()).isNull();
    }

    @Test
    void getAdminParkingSpotReservationDetailsThrowsWhenPeriodStartsInPast() {
        UUID adminId = UUID.randomUUID();
        OffsetDateTime pastStartsAt = OffsetDateTime.parse("2026-05-24T09:00:00+03:00");
        OffsetDateTime pastEndsAt = OffsetDateTime.parse("2026-05-24T12:00:00+03:00");

        assertThatThrownBy(() -> service.getAdminParkingSpotReservationDetails(
                adminId,
                UUID.randomUUID(),
                pastStartsAt,
                pastEndsAt
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("future");

        verify(parkingSpotRepository, never()).findByIdAndActiveTrue(any());
        verify(reservationRepository, never())
                .findFirstByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThanOrderByStartsAtAsc(
                        any(),
                        any(),
                        any(),
                        any()
                );
    }

    @Test
    void cancelReservationMarksReservationCancelled() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation reservation = createReservation(reservationId, user);
        OffsetDateTime oldUpdatedAt = reservation.getUpdatedAt();

        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        ReservationResponse response = service.cancelReservation(
                userId,
                reservationId,
                new CancelReservationRequest("No longer needed")
        );

        assertThat(response.id()).isEqualTo(reservationId);
        assertThat(response.status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(response.cancelledAt()).isNotNull();
        assertThat(response.cancelReason()).isEqualTo("No longer needed");
        assertThat(reservation.getUpdatedAt()).isAfter(oldUpdatedAt);

        verify(reservationRepository).save(reservation);
    }

    @Test
    void cancelReservationThrowsWhenReservationIsNotActiveOrDoesNotBelongToUser() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancelReservation(
                userId,
                reservationId,
                new CancelReservationRequest(null)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Active reservation not found");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void cancelReservationExpiresPastReservedReservationBeforeLookup() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation pastReservation = createReservation(reservationId, user);
        pastReservation.setStartsAt(OffsetDateTime.now(CLOCK).minusDays(1));
        pastReservation.setEndsAt(OffsetDateTime.now(CLOCK).minusDays(1).plusHours(1));

        when(reservationRepository.findByUserIdAndStatusAndEndsAtLessThanEqual(
                eq(userId),
                eq(ReservationStatus.RESERVED),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(pastReservation));
        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancelReservation(
                userId,
                reservationId,
                new CancelReservationRequest(null)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Active reservation not found");

        assertThat(pastReservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        verify(reservationRepository).saveAll(List.of(pastReservation));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void updateReservationPeriodChangesPeriod() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation reservation = createReservation(reservationId, user);
        OffsetDateTime newStartsAt = OffsetDateTime.parse("2026-05-25T13:00:00+03:00");
        OffsetDateTime newEndsAt = OffsetDateTime.parse("2026-05-25T15:00:00+03:00");
        OffsetDateTime oldUpdatedAt = reservation.getUpdatedAt();

        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsOverlappingReservationExcludingId(
                reservation.getParkingSpot().getId(),
                ReservationStatus.RESERVED,
                reservationId,
                newEndsAt,
                newStartsAt
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(reservation)).thenReturn(reservation);

        ReservationResponse response = service.updateReservationPeriod(
                userId,
                reservationId,
                new UpdateReservationPeriodRequest(newStartsAt, newEndsAt)
        );

        assertThat(response.id()).isEqualTo(reservationId);
        assertThat(response.startsAt()).isEqualTo(newStartsAt);
        assertThat(response.endsAt()).isEqualTo(newEndsAt);
        assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);
        assertThat(reservation.getUpdatedAt()).isAfter(oldUpdatedAt);

        verify(reservationRepository).saveAndFlush(reservation);
    }

    @Test
    void updateReservationPeriodThrowsWhenNewPeriodIsInvalid() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> service.updateReservationPeriod(
                userId,
                UUID.randomUUID(),
                new UpdateReservationPeriodRequest(STARTS_AT, STARTS_AT)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("start must be before end");

        verify(reservationRepository, never()).findByIdAndUserIdAndStatus(any(), any(), any());
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateReservationPeriodThrowsWhenChangedStartIsInPast() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation reservation = createReservation(reservationId, user);
        OffsetDateTime pastStartsAt = OffsetDateTime.parse("2026-05-24T09:00:00+03:00");
        OffsetDateTime futureEndsAt = OffsetDateTime.parse("2026-05-24T12:00:00+03:00");

        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> service.updateReservationPeriod(
                userId,
                reservationId,
                new UpdateReservationPeriodRequest(pastStartsAt, futureEndsAt)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("future");

        verify(reservationRepository, never()).existsOverlappingReservationExcludingId(any(), any(), any(), any(), any());
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateReservationPeriodAllowsExtendingAlreadyStartedReservation() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation reservation = createReservation(reservationId, user);
        OffsetDateTime startedAt = OffsetDateTime.parse("2026-05-24T09:00:00+03:00");
        OffsetDateTime newEndsAt = OffsetDateTime.parse("2026-05-24T13:00:00+03:00");
        reservation.setStartsAt(startedAt);
        reservation.setEndsAt(OffsetDateTime.parse("2026-05-24T12:00:00+03:00"));

        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsOverlappingReservationExcludingId(
                reservation.getParkingSpot().getId(),
                ReservationStatus.RESERVED,
                reservationId,
                newEndsAt,
                startedAt
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(reservation)).thenReturn(reservation);

        ReservationResponse response = service.updateReservationPeriod(
                userId,
                reservationId,
                new UpdateReservationPeriodRequest(startedAt, newEndsAt)
        );

        assertThat(response.startsAt()).isEqualTo(startedAt);
        assertThat(response.endsAt()).isEqualTo(newEndsAt);
    }

    @Test
    void updateReservationPeriodThrowsConflictWhenAnotherReservationOverlaps() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation reservation = createReservation(reservationId, user);
        OffsetDateTime newStartsAt = OffsetDateTime.parse("2026-05-25T13:00:00+03:00");
        OffsetDateTime newEndsAt = OffsetDateTime.parse("2026-05-25T15:00:00+03:00");

        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsOverlappingReservationExcludingId(
                reservation.getParkingSpot().getId(),
                ReservationStatus.RESERVED,
                reservationId,
                newEndsAt,
                newStartsAt
        )).thenReturn(true);

        assertThatThrownBy(() -> service.updateReservationPeriod(
                userId,
                reservationId,
                new UpdateReservationPeriodRequest(newStartsAt, newEndsAt)
        ))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("already reserved");

        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateReservationPeriodConvertsDatabaseOverlapConstraintToConflict() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation reservation = createReservation(reservationId, user);
        OffsetDateTime newStartsAt = OffsetDateTime.parse("2026-05-25T13:00:00+03:00");
        OffsetDateTime newEndsAt = OffsetDateTime.parse("2026-05-25T15:00:00+03:00");

        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsOverlappingReservationExcludingId(
                reservation.getParkingSpot().getId(),
                ReservationStatus.RESERVED,
                reservationId,
                newEndsAt,
                newStartsAt
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(reservation))
                .thenThrow(new DataIntegrityViolationException("constraint ex_reservations_spot_reserved_period"));

        assertThatThrownBy(() -> service.updateReservationPeriod(
                userId,
                reservationId,
                new UpdateReservationPeriodRequest(newStartsAt, newEndsAt)
        ))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("already reserved");
    }

    @Test
    void updateReservationPeriodAllowsAdjacentPeriodWhenOverlapRepositoryReportsNoConflict() {
        UUID userId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        User user = createUser(userId);
        Reservation reservation = createReservation(reservationId, user);
        OffsetDateTime adjacentStartsAt = ENDS_AT;
        OffsetDateTime adjacentEndsAt = OffsetDateTime.parse("2026-05-25T14:00:00+03:00");

        when(reservationRepository.findByIdAndUserIdAndStatus(
                reservationId,
                userId,
                ReservationStatus.RESERVED
        )).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsOverlappingReservationExcludingId(
                reservation.getParkingSpot().getId(),
                ReservationStatus.RESERVED,
                reservationId,
                adjacentEndsAt,
                adjacentStartsAt
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(reservation)).thenReturn(reservation);

        ReservationResponse response = service.updateReservationPeriod(
                userId,
                reservationId,
                new UpdateReservationPeriodRequest(adjacentStartsAt, adjacentEndsAt)
        );

        assertThat(response.startsAt()).isEqualTo(adjacentStartsAt);
        assertThat(response.endsAt()).isEqualTo(adjacentEndsAt);

        verify(reservationRepository).existsOverlappingReservationExcludingId(
                reservation.getParkingSpot().getId(),
                ReservationStatus.RESERVED,
                reservationId,
                adjacentEndsAt,
                adjacentStartsAt
        );
    }

    private ReservationService createServiceWithParkingLotAccess(
            UserParkingLotAccessRepository accessRepository
    ) {
        return new ReservationService(
                reservationRepository,
                vehicleRepository,
                parkingSpotRepository,
                accessRepository,
                LocalTime.parse("08:00"),
                LocalTime.parse("20:00"),
                PARKING_ZONE_ID,
                10,
                CLOCK
        );
    }

    private User createUser(UUID userId) {
        User user = new User();
        user.setId(userId);
        user.setEmail("teacher@vsu.ru");
        user.setPasswordHash("password-hash");
        user.setFullName("Teacher");
        user.setActive(true);
        user.setCreatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        user.setUpdatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        return user;
    }

    private Vehicle createVehicle(UUID vehicleId, User user) {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(vehicleId);
        vehicle.setUser(user);
        vehicle.setLicensePlate("A111AA36");
        vehicle.setBrand("Lada");
        vehicle.setModel("Vesta");
        vehicle.setWidthMeters(new BigDecimal("1.800"));
        vehicle.setLengthMeters(new BigDecimal("4.410"));
        vehicle.setHeightMeters(new BigDecimal("1.500"));
        vehicle.setActive(true);
        vehicle.setCreatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        vehicle.setUpdatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        return vehicle;
    }

    private ParkingSpot createParkingSpot(UUID parkingSpotId) {
        ParkingSpot parkingSpot = new ParkingSpot();
        parkingSpot.setId(parkingSpotId);
        parkingSpot.setParkingLevel(createParkingLevel(UUID.randomUUID()));
        parkingSpot.setCode("A01");
        parkingSpot.setZoneCode("A");
        parkingSpot.setSpotType(SpotType.STANDARD);
        parkingSpot.setPlacementType(PlacementType.PERPENDICULAR);
        parkingSpot.setWidthMeters(new BigDecimal("2.500"));
        parkingSpot.setLengthMeters(new BigDecimal("5.300"));
        parkingSpot.setX(new BigDecimal("62.973"));
        parkingSpot.setY(new BigDecimal("172.715"));
        parkingSpot.setDisplayWidth(new BigDecimal("2.146"));
        parkingSpot.setDisplayHeight(new BigDecimal("5.029"));
        parkingSpot.setRotationDeg(new BigDecimal("-19.023"));
        parkingSpot.setActive(true);
        parkingSpot.setCreatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        parkingSpot.setUpdatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        return parkingSpot;
    }

    private ParkingSpot createParkingSpot(UUID parkingSpotId, UUID parkingLotId) {
        ParkingSpot parkingSpot = createParkingSpot(parkingSpotId);
        parkingSpot.getParkingLevel().setParkingLot(createParkingLot(parkingLotId));
        return parkingSpot;
    }

    private ParkingLot createParkingLot(UUID parkingLotId) {
        ParkingLot parkingLot = new ParkingLot();
        parkingLot.setId(parkingLotId);
        parkingLot.setCode("LOT");
        parkingLot.setName("Parking lot");
        parkingLot.setActive(true);
        parkingLot.setCreatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        parkingLot.setUpdatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        return parkingLot;
    }

    private ParkingLevel createParkingLevel(UUID parkingLevelId) {
        ParkingLevel parkingLevel = new ParkingLevel();
        parkingLevel.setId(parkingLevelId);
        parkingLevel.setParkingLot(createParkingLot(UUID.randomUUID()));
        parkingLevel.setCode("GROUND");
        parkingLevel.setName("Ground");
        parkingLevel.setActive(true);
        parkingLevel.setCreatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        parkingLevel.setUpdatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        return parkingLevel;
    }

    private Reservation createReservation(UUID reservationId, User user) {
        Vehicle vehicle = createVehicle(UUID.randomUUID(), user);
        ParkingSpot parkingSpot = createParkingSpot(UUID.randomUUID());
        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setUser(user);
        reservation.setVehicle(vehicle);
        reservation.setParkingSpot(parkingSpot);
        reservation.setStartsAt(STARTS_AT);
        reservation.setEndsAt(ENDS_AT);
        reservation.setStatus(ReservationStatus.RESERVED);
        reservation.setCreatedByUser(user);
        reservation.setCreatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        reservation.setUpdatedAt(OffsetDateTime.now(CLOCK).minusDays(1));
        return reservation;
    }
}
