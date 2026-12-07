package ru.vsu.parking.parking.service;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.parking.domain.LevelType;
import ru.vsu.parking.parking.domain.LayoutElementType;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.domain.ParkingLayoutElement;
import ru.vsu.parking.parking.domain.ParkingLot;
import ru.vsu.parking.parking.domain.ParkingSpot;
import ru.vsu.parking.parking.domain.PlacementType;
import ru.vsu.parking.parking.domain.SpotType;
import ru.vsu.parking.parking.repository.ParkingLevelRepository;
import ru.vsu.parking.parking.repository.ParkingLayoutElementRepository;
import ru.vsu.parking.parking.repository.ParkingLotRepository;
import ru.vsu.parking.parking.repository.ParkingSpotRepository;
import ru.vsu.parking.parking.web.dto.ParkingLayoutElementResponse;
import ru.vsu.parking.parking.web.dto.CreateParkingLevelRequest;
import ru.vsu.parking.parking.web.dto.CreateParkingLotRequest;
import ru.vsu.parking.parking.web.dto.ParkingLayoutResponse;
import ru.vsu.parking.parking.web.dto.ParkingLevelResponse;
import ru.vsu.parking.parking.web.dto.ParkingLotResponse;
import ru.vsu.parking.parking.web.dto.ParkingSpotResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingLevelRequest;
import ru.vsu.parking.parking.web.dto.UpdateParkingLotRequest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ParkingAdminServiceTest {

    private final ParkingLotRepository parkingLotRepository = mock(ParkingLotRepository.class);
    private final ParkingLevelRepository parkingLevelRepository = mock(ParkingLevelRepository.class);
    private final ParkingSpotRepository parkingSpotRepository = mock(ParkingSpotRepository.class);
    private final ParkingLayoutElementRepository parkingLayoutElementRepository = mock(ParkingLayoutElementRepository.class);
    private final ParkingAdminService service = new ParkingAdminService(
            parkingLotRepository,
            parkingLevelRepository,
            parkingSpotRepository,
            parkingLayoutElementRepository
    );

    @Test
    void getParkingLotsReturnsLotsOrderedByRepository() {
        ParkingLot vsuParking = createParkingLot(UUID.randomUUID());
        ParkingLot undergroundParking = createParkingLot(UUID.randomUUID());
        undergroundParking.setCode("UNDERGROUND_TEST");
        undergroundParking.setName("Подземная парковка");
        undergroundParking.setDefaultLot(false);

        when(parkingLotRepository.findAllByOrderByCodeAsc())
                .thenReturn(List.of(undergroundParking, vsuParking));

        List<ParkingLotResponse> response = service.getParkingLots();

        assertThat(response).extracting(ParkingLotResponse::code)
                .containsExactly("UNDERGROUND_TEST", "VSU_MAIN");
        verify(parkingLotRepository).findAllByOrderByCodeAsc();
    }

    @Test
    void getParkingLotLayoutReturnsLevelsAndInactiveSpotsForAdminEditor() {
        UUID parkingLotId = UUID.randomUUID();
        UUID parkingLevelId = UUID.randomUUID();
        ParkingLot parkingLot = createParkingLot(parkingLotId);
        ParkingLevel parkingLevel = createParkingLevel(parkingLevelId, parkingLot);
        ParkingSpot activeSpot = createSpot(UUID.randomUUID(), "A01", true);
        ParkingSpot inactiveSpot = createSpot(UUID.randomUUID(), "A02", false);
        ParkingLayoutElement road = createLayoutElement(UUID.randomUUID(), parkingLevel);

        when(parkingLotRepository.findById(parkingLotId)).thenReturn(Optional.of(parkingLot));
        when(parkingLevelRepository.findByParkingLotIdOrderBySortOrderAsc(parkingLotId))
                .thenReturn(List.of(parkingLevel));
        when(parkingSpotRepository.findByParkingLevelIdOrderByCodeAsc(parkingLevelId))
                .thenReturn(List.of(activeSpot, inactiveSpot));
        when(parkingLayoutElementRepository.findByParkingLevelIdOrderBySortOrderAscLabelAsc(parkingLevelId))
                .thenReturn(List.of(road));

        ParkingLayoutResponse response = service.getParkingLotLayout(parkingLotId);

        assertThat(response.parkingLotId()).isEqualTo(parkingLotId);
        assertThat(response.levels()).hasSize(1);
        assertThat(response.levels().getFirst().spots()).hasSize(2);
        assertThat(response.levels().getFirst().elements()).hasSize(1);
        assertThat(response.levels().getFirst().spots()).extracting(ParkingSpotResponse::code)
                .containsExactly("A01", "A02");
        assertThat(response.levels().getFirst().spots()).extracting(ParkingSpotResponse::active)
                .containsExactly(true, false);
        assertThat(response.levels().getFirst().elements()).extracting(ParkingLayoutElementResponse::elementType)
                .containsExactly(LayoutElementType.ROAD);
    }

    @Test
    void createParkingLotSetsGeneratedFieldsAndDefaults() {
        when(parkingLotRepository.save(org.mockito.ArgumentMatchers.any(ParkingLot.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateParkingLotRequest request = new CreateParkingLotRequest(
                "UNDERGROUND_TEST",
                "Подземная парковка",
                "Учебный корпус",
                null,
                null
        );

        ParkingLotResponse response = service.createParkingLot(request);

        assertThat(response.id()).isNotNull();
        assertThat(response.code()).isEqualTo("UNDERGROUND_TEST");
        assertThat(response.name()).isEqualTo("Подземная парковка");
        assertThat(response.address()).isEqualTo("Учебный корпус");
        assertThat(response.defaultLot()).isFalse();
        assertThat(response.active()).isTrue();

        verify(parkingLotRepository).save(org.mockito.ArgumentMatchers.argThat(parkingLot ->
                parkingLot.getId() != null
                        && parkingLot.getCreatedAt() != null
                        && parkingLot.getUpdatedAt() != null
                        && parkingLot.isActive()
        ));
        verify(parkingLotRepository, never()).findByDefaultLotTrue();
    }

    @Test
    void updateParkingLotUpdatesOnlyProvidedFields() {
        UUID parkingLotId = UUID.randomUUID();
        ParkingLot parkingLot = createParkingLot(parkingLotId);

        when(parkingLotRepository.findById(parkingLotId)).thenReturn(Optional.of(parkingLot));
        when(parkingLotRepository.save(parkingLot)).thenReturn(parkingLot);

        UpdateParkingLotRequest request = new UpdateParkingLotRequest(
                null,
                "Парковка с обновленным названием",
                null,
                null,
                false
        );

        ParkingLotResponse response = service.updateParkingLot(parkingLotId, request);

        assertThat(response.id()).isEqualTo(parkingLotId);
        assertThat(response.code()).isEqualTo("VSU_MAIN");
        assertThat(response.name()).isEqualTo("Парковка с обновленным названием");
        assertThat(response.address()).isEqualTo("Воронежский государственный университет");
        assertThat(response.defaultLot()).isTrue();
        assertThat(response.active()).isFalse();

        verify(parkingLotRepository).save(parkingLot);
        verify(parkingLotRepository, never()).findByDefaultLotTrue();
    }

    @Test
    void createDefaultParkingLotClearsPreviousDefaultLot() {
        ParkingLot previousDefaultLot = createParkingLot(UUID.randomUUID());

        when(parkingLotRepository.findByDefaultLotTrue()).thenReturn(List.of(previousDefaultLot));
        when(parkingLotRepository.save(org.mockito.ArgumentMatchers.any(ParkingLot.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateParkingLotRequest request = new CreateParkingLotRequest(
                "B1_PARKING",
                "Подземная парковка B1",
                null,
                true,
                true
        );

        ParkingLotResponse response = service.createParkingLot(request);

        assertThat(response.defaultLot()).isTrue();
        assertThat(previousDefaultLot.isDefaultLot()).isFalse();

        verify(parkingLotRepository).save(previousDefaultLot);
    }

    @Test
    void updateParkingLotThrowsWhenParkingLotNotFound() {
        UUID parkingLotId = UUID.randomUUID();

        when(parkingLotRepository.findById(parkingLotId)).thenReturn(Optional.empty());

        UpdateParkingLotRequest request = new UpdateParkingLotRequest(
                null,
                "Новая парковка",
                null,
                null,
                null
        );

        assertThatThrownBy(() -> service.updateParkingLot(parkingLotId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parking lot not found");
    }

    @Test
    void deleteParkingLotDeletesNonDefaultLotWithoutLevels() {
        UUID parkingLotId = UUID.randomUUID();
        ParkingLot parkingLot = createParkingLot(parkingLotId);
        parkingLot.setDefaultLot(false);

        when(parkingLotRepository.findById(parkingLotId)).thenReturn(Optional.of(parkingLot));
        when(parkingLevelRepository.existsByParkingLotId(parkingLotId)).thenReturn(false);

        service.deleteParkingLot(parkingLotId);

        verify(parkingLotRepository).delete(parkingLot);
    }

    @Test
    void deleteParkingLotThrowsWhenParkingLotIsDefault() {
        UUID parkingLotId = UUID.randomUUID();
        ParkingLot parkingLot = createParkingLot(parkingLotId);

        when(parkingLotRepository.findById(parkingLotId)).thenReturn(Optional.of(parkingLot));

        assertThatThrownBy(() -> service.deleteParkingLot(parkingLotId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot delete default parking lot");
    }

    @Test
    void deleteParkingLotThrowsWhenParkingLotHasLevels() {
        UUID parkingLotId = UUID.randomUUID();
        ParkingLot parkingLot = createParkingLot(parkingLotId);
        parkingLot.setDefaultLot(false);

        when(parkingLotRepository.findById(parkingLotId)).thenReturn(Optional.of(parkingLot));
        when(parkingLevelRepository.existsByParkingLotId(parkingLotId)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteParkingLot(parkingLotId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot delete parking lot with levels");
    }

    @Test
    void createParkingLevelLinksItToParkingLot() {
        UUID parkingLotId = UUID.randomUUID();
        ParkingLot parkingLot = createParkingLot(parkingLotId);

        when(parkingLotRepository.findById(parkingLotId)).thenReturn(Optional.of(parkingLot));
        when(parkingLevelRepository.save(org.mockito.ArgumentMatchers.any(ParkingLevel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateParkingLevelRequest request = new CreateParkingLevelRequest(
                "B1",
                "-1 этаж",
                LevelType.UNDERGROUND,
                null,
                new BigDecimal("1000.000"),
                new BigDecimal("700.000"),
                "/plans/b1.svg",
                null
        );

        ParkingLevelResponse response = service.createParkingLevel(parkingLotId, request);

        assertThat(response.id()).isNotNull();
        assertThat(response.code()).isEqualTo("B1");
        assertThat(response.name()).isEqualTo("-1 этаж");
        assertThat(response.levelType()).isEqualTo(LevelType.UNDERGROUND);
        assertThat(response.sortOrder()).isZero();
        assertThat(response.schemeWidth()).isEqualByComparingTo("1000.000");
        assertThat(response.schemeHeight()).isEqualByComparingTo("700.000");
        assertThat(response.backgroundImageUrl()).isEqualTo("/plans/b1.svg");
        assertThat(response.active()).isTrue();
        assertThat(response.spots()).isEmpty();
        assertThat(response.elements()).isEmpty();

        verify(parkingLevelRepository).save(org.mockito.ArgumentMatchers.argThat(parkingLevel ->
                parkingLevel.getId() != null
                        && parkingLevel.getParkingLot() == parkingLot
                        && parkingLevel.getCreatedAt() != null
                        && parkingLevel.getUpdatedAt() != null
        ));
    }

    @Test
    void updateParkingLevelUpdatesOnlyProvidedFields() {
        UUID parkingLevelId = UUID.randomUUID();
        ParkingLevel parkingLevel = createParkingLevel(parkingLevelId, createParkingLot(UUID.randomUUID()));

        when(parkingLevelRepository.findById(parkingLevelId)).thenReturn(Optional.of(parkingLevel));
        when(parkingLevelRepository.save(parkingLevel)).thenReturn(parkingLevel);

        UpdateParkingLevelRequest request = new UpdateParkingLevelRequest(
                null,
                null,
                LevelType.MULTI_LEVEL,
                2,
                new BigDecimal("1200.000"),
                null,
                null,
                false
        );

        ParkingLevelResponse response = service.updateParkingLevel(parkingLevelId, request);

        assertThat(response.id()).isEqualTo(parkingLevelId);
        assertThat(response.code()).isEqualTo("GROUND");
        assertThat(response.name()).isEqualTo("Наземный уровень");
        assertThat(response.levelType()).isEqualTo(LevelType.MULTI_LEVEL);
        assertThat(response.sortOrder()).isEqualTo(2);
        assertThat(response.schemeWidth()).isEqualByComparingTo("1200.000");
        assertThat(response.schemeHeight()).isEqualByComparingTo("231.775");
        assertThat(response.active()).isFalse();
        assertThat(response.elements()).isEmpty();

        verify(parkingLevelRepository).save(parkingLevel);
    }

    @Test
    void createParkingLevelThrowsWhenParkingLotNotFound() {
        UUID parkingLotId = UUID.randomUUID();

        when(parkingLotRepository.findById(parkingLotId)).thenReturn(Optional.empty());

        CreateParkingLevelRequest request = new CreateParkingLevelRequest(
                "B1",
                "-1 этаж",
                LevelType.UNDERGROUND,
                1,
                BigDecimal.TEN,
                BigDecimal.TEN,
                null,
                true
        );

        assertThatThrownBy(() -> service.createParkingLevel(parkingLotId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parking lot not found");
    }

    @Test
    void updateParkingLevelThrowsWhenParkingLevelNotFound() {
        UUID parkingLevelId = UUID.randomUUID();

        when(parkingLevelRepository.findById(parkingLevelId)).thenReturn(Optional.empty());

        UpdateParkingLevelRequest request = new UpdateParkingLevelRequest(
                null,
                "Новый уровень",
                null,
                null,
                null,
                null,
                null,
                null
        );

        assertThatThrownBy(() -> service.updateParkingLevel(parkingLevelId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parking level not found");
    }

    @Test
    void deleteParkingLevelDeletesLevelWithoutSpots() {
        UUID parkingLevelId = UUID.randomUUID();
        ParkingLevel parkingLevel = createParkingLevel(parkingLevelId, createParkingLot(UUID.randomUUID()));

        when(parkingLevelRepository.findById(parkingLevelId)).thenReturn(Optional.of(parkingLevel));
        when(parkingSpotRepository.existsByParkingLevelId(parkingLevelId)).thenReturn(false);

        service.deleteParkingLevel(parkingLevelId);

        verify(parkingLevelRepository).delete(parkingLevel);
    }

    @Test
    void deleteParkingLevelThrowsWhenLevelHasSpots() {
        UUID parkingLevelId = UUID.randomUUID();
        ParkingLevel parkingLevel = createParkingLevel(parkingLevelId, createParkingLot(UUID.randomUUID()));

        when(parkingLevelRepository.findById(parkingLevelId)).thenReturn(Optional.of(parkingLevel));
        when(parkingSpotRepository.existsByParkingLevelId(parkingLevelId)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteParkingLevel(parkingLevelId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot delete parking level with spots");
    }

    private ParkingLot createParkingLot(UUID parkingLotId) {
        ParkingLot parkingLot = new ParkingLot();
        parkingLot.setId(parkingLotId);
        parkingLot.setCode("VSU_MAIN");
        parkingLot.setName("Парковка ВГУ");
        parkingLot.setAddress("Воронежский государственный университет");
        parkingLot.setDefaultLot(true);
        parkingLot.setActive(true);
        parkingLot.setCreatedAt(OffsetDateTime.now().minusDays(1));
        parkingLot.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return parkingLot;
    }

    private ParkingLevel createParkingLevel(UUID parkingLevelId, ParkingLot parkingLot) {
        ParkingLevel parkingLevel = new ParkingLevel();
        parkingLevel.setId(parkingLevelId);
        parkingLevel.setParkingLot(parkingLot);
        parkingLevel.setCode("GROUND");
        parkingLevel.setName("Наземный уровень");
        parkingLevel.setLevelType(LevelType.SURFACE);
        parkingLevel.setSortOrder(0);
        parkingLevel.setSchemeWidth(new BigDecimal("225.160"));
        parkingLevel.setSchemeHeight(new BigDecimal("231.775"));
        parkingLevel.setBackgroundImageUrl(null);
        parkingLevel.setActive(true);
        parkingLevel.setCreatedAt(OffsetDateTime.now().minusDays(1));
        parkingLevel.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return parkingLevel;
    }

    private ParkingSpot createSpot(UUID spotId, String code, boolean active) {
        ParkingSpot spot = new ParkingSpot();
        spot.setId(spotId);
        spot.setCode(code);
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
        spot.setActive(active);
        spot.setCreatedAt(OffsetDateTime.now().minusDays(1));
        spot.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return spot;
    }

    private ParkingLayoutElement createLayoutElement(UUID elementId, ParkingLevel parkingLevel) {
        ParkingLayoutElement element = new ParkingLayoutElement();
        element.setId(elementId);
        element.setParkingLevel(parkingLevel);
        element.setElementType(LayoutElementType.ROAD);
        element.setLabel("Главный проезд");
        element.setX(new BigDecimal("120.000"));
        element.setY(new BigDecimal("80.000"));
        element.setDisplayWidth(new BigDecimal("80.000"));
        element.setDisplayHeight(new BigDecimal("12.000"));
        element.setRotationDeg(BigDecimal.ZERO);
        element.setSortOrder(0);
        element.setActive(true);
        element.setCreatedAt(OffsetDateTime.now().minusDays(1));
        element.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return element;
    }
}
