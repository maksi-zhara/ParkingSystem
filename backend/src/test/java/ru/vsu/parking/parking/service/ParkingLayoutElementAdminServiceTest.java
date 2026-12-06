package ru.vsu.parking.parking.service;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.parking.domain.LayoutElementType;
import ru.vsu.parking.parking.domain.ParkingLayoutElement;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.repository.ParkingLayoutElementRepository;
import ru.vsu.parking.parking.repository.ParkingLevelRepository;
import ru.vsu.parking.parking.web.dto.CreateParkingLayoutElementRequest;
import ru.vsu.parking.parking.web.dto.ParkingLayoutElementResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingLayoutElementRequest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ParkingLayoutElementAdminServiceTest {

    private final ParkingLayoutElementRepository parkingLayoutElementRepository = mock(ParkingLayoutElementRepository.class);
    private final ParkingLevelRepository parkingLevelRepository = mock(ParkingLevelRepository.class);
    private final ParkingLayoutElementAdminService service = new ParkingLayoutElementAdminService(
            parkingLayoutElementRepository,
            parkingLevelRepository
    );

    @Test
    void createElementLinksItToParkingLevelAndSetsDefaults() {
        UUID parkingLevelId = UUID.randomUUID();
        ParkingLevel parkingLevel = new ParkingLevel();
        parkingLevel.setId(parkingLevelId);

        when(parkingLevelRepository.findById(parkingLevelId)).thenReturn(Optional.of(parkingLevel));
        when(parkingLayoutElementRepository.save(org.mockito.ArgumentMatchers.any(ParkingLayoutElement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateParkingLayoutElementRequest request = new CreateParkingLayoutElementRequest(
                LayoutElementType.ENTRY,
                "Въезд",
                new BigDecimal("20.000"),
                new BigDecimal("30.000"),
                new BigDecimal("24.000"),
                new BigDecimal("12.000"),
                BigDecimal.ZERO,
                null,
                null
        );

        ParkingLayoutElementResponse response = service.createElement(parkingLevelId, request);

        assertThat(response.id()).isNotNull();
        assertThat(response.elementType()).isEqualTo(LayoutElementType.ENTRY);
        assertThat(response.label()).isEqualTo("Въезд");
        assertThat(response.sortOrder()).isZero();
        assertThat(response.active()).isTrue();

        verify(parkingLayoutElementRepository).save(org.mockito.ArgumentMatchers.argThat(element ->
                element.getId() != null
                        && element.getParkingLevel() == parkingLevel
                        && element.getCreatedAt() != null
                        && element.getUpdatedAt() != null
        ));
    }

    @Test
    void updateElementUpdatesOnlyProvidedFields() {
        UUID elementId = UUID.randomUUID();
        ParkingLayoutElement element = createElement(elementId);

        when(parkingLayoutElementRepository.findById(elementId)).thenReturn(Optional.of(element));
        when(parkingLayoutElementRepository.save(element)).thenReturn(element);

        UpdateParkingLayoutElementRequest request = new UpdateParkingLayoutElementRequest(
                null,
                "Центральный проезд",
                new BigDecimal("70.500"),
                null,
                null,
                new BigDecimal("18.000"),
                new BigDecimal("15.000"),
                2,
                false
        );

        ParkingLayoutElementResponse response = service.updateElement(elementId, request);

        assertThat(response.id()).isEqualTo(elementId);
        assertThat(response.elementType()).isEqualTo(LayoutElementType.ROAD);
        assertThat(response.label()).isEqualTo("Центральный проезд");
        assertThat(response.x()).isEqualByComparingTo("70.500");
        assertThat(response.y()).isEqualByComparingTo("80.000");
        assertThat(response.displayHeight()).isEqualByComparingTo("18.000");
        assertThat(response.rotationDeg()).isEqualByComparingTo("15.000");
        assertThat(response.sortOrder()).isEqualTo(2);
        assertThat(response.active()).isFalse();

        verify(parkingLayoutElementRepository).save(element);
    }

    @Test
    void updateElementThrowsWhenElementNotFound() {
        UUID elementId = UUID.randomUUID();

        when(parkingLayoutElementRepository.findById(elementId)).thenReturn(Optional.empty());

        UpdateParkingLayoutElementRequest request = new UpdateParkingLayoutElementRequest(
                null,
                null,
                BigDecimal.ONE,
                null,
                null,
                null,
                null,
                null,
                null
        );

        assertThatThrownBy(() -> service.updateElement(elementId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parking layout element not found");
    }

    @Test
    void deleteElementDeletesSelectedElement() {
        UUID elementId = UUID.randomUUID();
        ParkingLayoutElement element = createElement(elementId);

        when(parkingLayoutElementRepository.findById(elementId)).thenReturn(Optional.of(element));

        service.deleteElement(elementId);

        verify(parkingLayoutElementRepository).delete(element);
    }

    private ParkingLayoutElement createElement(UUID elementId) {
        ParkingLevel parkingLevel = new ParkingLevel();
        parkingLevel.setId(UUID.randomUUID());

        ParkingLayoutElement element = new ParkingLayoutElement();
        element.setId(elementId);
        element.setParkingLevel(parkingLevel);
        element.setElementType(LayoutElementType.ROAD);
        element.setLabel("Проезд");
        element.setX(new BigDecimal("60.000"));
        element.setY(new BigDecimal("80.000"));
        element.setDisplayWidth(new BigDecimal("120.000"));
        element.setDisplayHeight(new BigDecimal("16.000"));
        element.setRotationDeg(BigDecimal.ZERO);
        element.setSortOrder(0);
        element.setActive(true);
        element.setCreatedAt(OffsetDateTime.now().minusDays(1));
        element.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return element;
    }
}
