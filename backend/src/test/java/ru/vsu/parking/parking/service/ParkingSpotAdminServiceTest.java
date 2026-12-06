package ru.vsu.parking.parking.service;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.domain.ParkingSpot;
import ru.vsu.parking.parking.domain.PlacementType;
import ru.vsu.parking.parking.domain.SpotType;
import ru.vsu.parking.parking.repository.ParkingLevelRepository;
import ru.vsu.parking.parking.repository.ParkingSpotRepository;
import ru.vsu.parking.parking.web.dto.ParkingSpotResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingSpotRequest;
import ru.vsu.parking.reservation.repository.ReservationRepository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ParkingSpotAdminServiceTest {
    private final ParkingLevelRepository parkingLevelRepository = mock(ParkingLevelRepository.class);
    private final ParkingSpotRepository parkingSpotRepository = mock(ParkingSpotRepository.class);
    private final ReservationRepository reservationRepository = mock(ReservationRepository.class);
    private final ParkingSpotAdminService service = new ParkingSpotAdminService(
            parkingSpotRepository,
            parkingLevelRepository,
            reservationRepository
    );

    @Test
    void updateSpotUpdatesOnlyProvidedFields() {
        UUID spotId = UUID.randomUUID();
        ParkingSpot spot = createSpot(spotId);

        when(parkingSpotRepository.findById(spotId)).thenReturn(Optional.of(spot));
        when(parkingSpotRepository.save(spot)).thenReturn(spot);

        UpdateParkingSpotRequest request = new UpdateParkingSpotRequest(
                null,
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("70.500"),
                new BigDecimal("170.250"),
                null,
                null,
                new BigDecimal("-18.500"),
                false
        );

        ParkingSpotResponse response = service.updateSpot(spotId, request);

        assertThat(response.id()).isEqualTo(spotId);
        assertThat(response.code()).isEqualTo("A01");
        assertThat(response.zoneCode()).isEqualTo("A");
        assertThat(response.x()).isEqualByComparingTo("70.500");
        assertThat(response.y()).isEqualByComparingTo("170.250");
        assertThat(response.rotationDeg()).isEqualByComparingTo("-18.500");
        assertThat(response.active()).isFalse();

        verify(parkingSpotRepository).save(spot);
    }

    @Test
    void updateSpotThrowsWhenSpotNotFound() {
        UUID spotId = UUID.randomUUID();

        when(parkingSpotRepository.findById(spotId)).thenReturn(Optional.empty());

        UpdateParkingSpotRequest request = new UpdateParkingSpotRequest(
                null,
                null,
                null,
                null,
                null,
                null,
                BigDecimal.ONE,
                null,
                null,
                null,
                null,
                null
        );

        assertThatThrownBy(() -> service.updateSpot(spotId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parking spot not found");
    }

    @Test
    void deleteSpotDeletesWhenThereAreNoReservations() {
        UUID spotId = UUID.randomUUID();
        ParkingSpot spot = createSpot(spotId);

        when(parkingSpotRepository.findById(spotId)).thenReturn(Optional.of(spot));
        when(reservationRepository.existsByParkingSpotId(spotId)).thenReturn(false);

        service.deleteSpot(spotId);

        verify(parkingSpotRepository).delete(spot);
    }

    @Test
    void deleteSpotThrowsWhenSpotHasReservations() {
        UUID spotId = UUID.randomUUID();
        ParkingSpot spot = createSpot(spotId);

        when(parkingSpotRepository.findById(spotId)).thenReturn(Optional.of(spot));
        when(reservationRepository.existsByParkingSpotId(spotId)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteSpot(spotId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot delete parking spot with reservations");
    }

    private ParkingSpot createSpot(UUID spotId) {
        ParkingSpot spot = new ParkingSpot();
        ParkingLevel level = new ParkingLevel();
        level.setId(UUID.randomUUID());
        spot.setId(spotId);
        spot.setParkingLevel(level);
        spot.setCode("A01");
        spot.setZoneCode("A");
        spot.setSpotType(SpotType.STANDARD);
        spot.setPlacementType(PlacementType.PERPENDICULAR);
        spot.setWidthMeters(new BigDecimal("2.500"));
        spot.setLengthMeters(new BigDecimal("5.300"));
        spot.setX(new BigDecimal("62.973"));
        spot.setY(new BigDecimal("172.715"));
        spot.setDisplayWidth(new BigDecimal("2.146"));
        spot.setDisplayHeight(new BigDecimal("5.029"));
        spot.setRotationDeg(new BigDecimal("-19.023"));
        spot.setActive(true);
        spot.setCreatedAt(OffsetDateTime.now().minusDays(1));
        spot.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return spot;
    }
}
