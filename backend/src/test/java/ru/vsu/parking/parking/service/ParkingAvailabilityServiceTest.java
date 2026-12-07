package ru.vsu.parking.parking.service;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.domain.ParkingSpot;
import ru.vsu.parking.parking.domain.PlacementType;
import ru.vsu.parking.parking.domain.SpotType;
import ru.vsu.parking.parking.repository.ParkingLevelRepository;
import ru.vsu.parking.parking.repository.ParkingSpotRepository;
import ru.vsu.parking.parking.web.dto.ParkingLevelAvailabilityResponse;
import ru.vsu.parking.parking.web.dto.ParkingSpotAvailabilityStatus;
import ru.vsu.parking.reservation.domain.ReservationStatus;
import ru.vsu.parking.reservation.repository.ReservationRepository;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.vehicle.domain.Vehicle;
import ru.vsu.parking.vehicle.repository.VehicleRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ParkingAvailabilityServiceTest {

    private static final OffsetDateTime STARTS_AT = OffsetDateTime.parse("2026-05-25T09:00:00+03:00");
    private static final OffsetDateTime ENDS_AT = OffsetDateTime.parse("2026-05-25T12:00:00+03:00");
    private static final ZoneId PARKING_ZONE_ID = ZoneId.of("Europe/Moscow");
    private static final Clock CLOCK = Clock.fixed(
            OffsetDateTime.parse("2026-05-24T10:00:00+03:00").toInstant(),
            PARKING_ZONE_ID
    );

    private final ParkingLevelRepository parkingLevelRepository = mock(ParkingLevelRepository.class);
    private final ParkingSpotRepository parkingSpotRepository = mock(ParkingSpotRepository.class);
    private final VehicleRepository vehicleRepository = mock(VehicleRepository.class);
    private final ReservationRepository reservationRepository = mock(ReservationRepository.class);
    private final ParkingAvailabilityService service = new ParkingAvailabilityService(
            parkingLevelRepository,
            parkingSpotRepository,
            vehicleRepository,
            reservationRepository,
            null,
            LocalTime.parse("08:00"),
            LocalTime.parse("20:00"),
            PARKING_ZONE_ID,
            CLOCK
    );

    @Test
    void getLevelAvailabilityReturnsStatusesForAllSpots() {
        UUID userId = UUID.randomUUID();
        UUID parkingLevelId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user);
        ParkingSpot availableSpot = createSpot(UUID.randomUUID(), "A01", true);
        ParkingSpot occupiedSpot = createSpot(UUID.randomUUID(), "A02", true);
        ParkingSpot smallSpot = createSpot(UUID.randomUUID(), "A03", true);
        ParkingSpot inactiveSpot = createSpot(UUID.randomUUID(), "A04", false);
        smallSpot.setWidthMeters(new BigDecimal("1.700"));

        when(parkingLevelRepository.findByIdAndActiveTrue(parkingLevelId))
                .thenReturn(Optional.of(createLevel(parkingLevelId)));
        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(reservationRepository.findOccupiedParkingSpotIds(
                parkingLevelId,
                ReservationStatus.RESERVED,
                ENDS_AT,
                STARTS_AT
        )).thenReturn(List.of(occupiedSpot.getId()));
        when(parkingSpotRepository.findByParkingLevelIdOrderByCodeAsc(parkingLevelId))
                .thenReturn(List.of(availableSpot, occupiedSpot, smallSpot, inactiveSpot));

        ParkingLevelAvailabilityResponse response = service.getLevelAvailability(
                userId,
                parkingLevelId,
                vehicleId,
                STARTS_AT,
                ENDS_AT
        );

        assertThat(response.parkingLevelId()).isEqualTo(parkingLevelId);
        assertThat(response.vehicleId()).isEqualTo(vehicleId);
        assertThat(response.startsAt()).isEqualTo(STARTS_AT);
        assertThat(response.endsAt()).isEqualTo(ENDS_AT);
        assertThat(response.spots()).hasSize(4);

        assertThat(response.spots())
                .extracting(spot -> spot.code() + ":" + spot.availabilityStatus())
                .containsExactly(
                        "A01:" + ParkingSpotAvailabilityStatus.AVAILABLE,
                        "A02:" + ParkingSpotAvailabilityStatus.OCCUPIED,
                        "A03:" + ParkingSpotAvailabilityStatus.DOES_NOT_FIT,
                        "A04:" + ParkingSpotAvailabilityStatus.INACTIVE
                );

        assertThat(response.spots().get(0).reason()).isNull();
        assertThat(response.spots().get(1).reason()).contains("occupied");
        assertThat(response.spots().get(2).reason()).contains("does not fit");
        assertThat(response.spots().get(3).reason()).contains("inactive");
    }

    @Test
    void getLevelAvailabilityAcceptsUtcInstantInsideParkingTimeZoneWorkingHours() {
        UUID userId = UUID.randomUUID();
        UUID parkingLevelId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        OffsetDateTime startsAtUtc = OffsetDateTime.parse("2026-05-29T07:00:00Z");
        OffsetDateTime endsAtUtc = OffsetDateTime.parse("2026-05-29T09:00:00Z");
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user);
        ParkingSpot availableSpot = createSpot(UUID.randomUUID(), "A01", true);

        when(parkingLevelRepository.findByIdAndActiveTrue(parkingLevelId))
                .thenReturn(Optional.of(createLevel(parkingLevelId)));
        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(reservationRepository.findOccupiedParkingSpotIds(
                parkingLevelId,
                ReservationStatus.RESERVED,
                endsAtUtc,
                startsAtUtc
        )).thenReturn(List.of());
        when(parkingSpotRepository.findByParkingLevelIdOrderByCodeAsc(parkingLevelId))
                .thenReturn(List.of(availableSpot));

        ParkingLevelAvailabilityResponse response = service.getLevelAvailability(
                userId,
                parkingLevelId,
                vehicleId,
                startsAtUtc,
                endsAtUtc
        );

        assertThat(response.spots())
                .extracting(spot -> spot.code() + ":" + spot.availabilityStatus())
                .containsExactly("A01:" + ParkingSpotAvailabilityStatus.AVAILABLE);
    }

    @Test
    void getLevelAvailabilityThrowsWhenVehicleDoesNotBelongToUserOrInactive() {
        UUID userId = UUID.randomUUID();
        UUID parkingLevelId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();

        when(parkingLevelRepository.findByIdAndActiveTrue(parkingLevelId))
                .thenReturn(Optional.of(createLevel(parkingLevelId)));
        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getLevelAvailability(
                userId,
                parkingLevelId,
                vehicleId,
                STARTS_AT,
                ENDS_AT
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Vehicle not found");

        verify(reservationRepository, never()).findOccupiedParkingSpotIds(any(), any(), any(), any());
        verify(parkingSpotRepository, never()).findByParkingLevelIdOrderByCodeAsc(any());
    }

    @Test
    void getLevelAvailabilityAllowsParkingAdminToCheckWithoutVehicle() {
        UUID userId = UUID.randomUUID();
        UUID parkingLevelId = UUID.randomUUID();
        ParkingSpot availableSpot = createSpot(UUID.randomUUID(), "A01", true);
        ParkingSpot occupiedSpot = createSpot(UUID.randomUUID(), "A02", true);
        ParkingSpot smallSpot = createSpot(UUID.randomUUID(), "A03", true);
        ParkingSpot inactiveSpot = createSpot(UUID.randomUUID(), "A04", false);
        smallSpot.setWidthMeters(new BigDecimal("1.700"));

        when(parkingLevelRepository.findByIdAndActiveTrue(parkingLevelId))
                .thenReturn(Optional.of(createLevel(parkingLevelId)));
        when(reservationRepository.findOccupiedParkingSpotIds(
                parkingLevelId,
                ReservationStatus.RESERVED,
                ENDS_AT,
                STARTS_AT
        )).thenReturn(List.of(occupiedSpot.getId()));
        when(parkingSpotRepository.findByParkingLevelIdOrderByCodeAsc(parkingLevelId))
                .thenReturn(List.of(availableSpot, occupiedSpot, smallSpot, inactiveSpot));

        ParkingLevelAvailabilityResponse response = service.getLevelAvailability(
                userId,
                true,
                parkingLevelId,
                null,
                STARTS_AT,
                ENDS_AT
        );

        assertThat(response.vehicleId()).isNull();
        assertThat(response.spots())
                .extracting(spot -> spot.code() + ":" + spot.availabilityStatus())
                .containsExactly(
                        "A01:" + ParkingSpotAvailabilityStatus.AVAILABLE,
                        "A02:" + ParkingSpotAvailabilityStatus.OCCUPIED,
                        "A03:" + ParkingSpotAvailabilityStatus.AVAILABLE,
                        "A04:" + ParkingSpotAvailabilityStatus.INACTIVE
                );

        verify(vehicleRepository, never()).findByIdAndUserIdAndActiveTrue(any(), any());
    }

    @Test
    void getLevelAvailabilityRequiresVehicleForRegularUser() {
        UUID userId = UUID.randomUUID();
        UUID parkingLevelId = UUID.randomUUID();

        when(parkingLevelRepository.findByIdAndActiveTrue(parkingLevelId))
                .thenReturn(Optional.of(createLevel(parkingLevelId)));

        assertThatThrownBy(() -> service.getLevelAvailability(
                userId,
                false,
                parkingLevelId,
                null,
                STARTS_AT,
                ENDS_AT
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Vehicle is required");

        verify(vehicleRepository, never()).findByIdAndUserIdAndActiveTrue(any(), any());
        verify(reservationRepository, never()).findOccupiedParkingSpotIds(any(), any(), any(), any());
        verify(parkingSpotRepository, never()).findByParkingLevelIdOrderByCodeAsc(any());
    }

    @Test
    void getLevelAvailabilityThrowsWhenLevelIsInactiveOrMissing() {
        UUID userId = UUID.randomUUID();
        UUID parkingLevelId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();

        when(parkingLevelRepository.findByIdAndActiveTrue(parkingLevelId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getLevelAvailability(
                userId,
                parkingLevelId,
                vehicleId,
                STARTS_AT,
                ENDS_AT
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parking level not found");

        verify(vehicleRepository, never()).findByIdAndUserIdAndActiveTrue(any(), any());
        verify(reservationRepository, never()).findOccupiedParkingSpotIds(any(), any(), any(), any());
    }

    @Test
    void getLevelAvailabilityThrowsWhenPeriodIsInvalid() {
        assertThatThrownBy(() -> service.getLevelAvailability(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                STARTS_AT,
                STARTS_AT
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("start must be before end");

        verify(parkingLevelRepository, never()).findByIdAndActiveTrue(any());
    }

    @Test
    void getLevelAvailabilityThrowsWhenPeriodIsOutsideWorkingHours() {
        assertThatThrownBy(() -> service.getLevelAvailability(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-05-25T07:30:00+03:00"),
                OffsetDateTime.parse("2026-05-25T09:00:00+03:00")
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("working hours");

        verify(parkingLevelRepository, never()).findByIdAndActiveTrue(any());
    }

    @Test
    void getLevelAvailabilityThrowsWhenPeriodStartsInPast() {
        assertThatThrownBy(() -> service.getLevelAvailability(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-05-24T09:00:00+03:00"),
                OffsetDateTime.parse("2026-05-24T12:00:00+03:00")
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("future");

        verify(parkingLevelRepository, never()).findByIdAndActiveTrue(any());
    }

    private ParkingLevel createLevel(UUID parkingLevelId) {
        ParkingLevel level = new ParkingLevel();
        level.setId(parkingLevelId);
        level.setCode("GROUND");
        level.setName("Ground");
        level.setActive(true);
        level.setCreatedAt(OffsetDateTime.now().minusDays(1));
        level.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return level;
    }

    private User createUser(UUID userId) {
        User user = new User();
        user.setId(userId);
        user.setEmail("teacher@vsu.ru");
        user.setPasswordHash("password-hash");
        user.setFullName("Teacher");
        user.setActive(true);
        user.setCreatedAt(OffsetDateTime.now().minusDays(1));
        user.setUpdatedAt(OffsetDateTime.now().minusDays(1));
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
        vehicle.setCreatedAt(OffsetDateTime.now().minusDays(1));
        vehicle.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return vehicle;
    }

    private ParkingSpot createSpot(UUID spotId, String code, boolean active) {
        ParkingSpot parkingSpot = new ParkingSpot();
        parkingSpot.setId(spotId);
        parkingSpot.setCode(code);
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
        parkingSpot.setActive(active);
        parkingSpot.setCreatedAt(OffsetDateTime.now().minusDays(1));
        parkingSpot.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return parkingSpot;
    }
}
