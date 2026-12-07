package ru.vsu.parking.parking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.parking.domain.ParkingLayoutElement;
import ru.vsu.parking.parking.domain.ParkingLevel;
import ru.vsu.parking.parking.repository.ParkingLayoutElementRepository;
import ru.vsu.parking.parking.repository.ParkingLevelRepository;
import ru.vsu.parking.parking.web.dto.CreateParkingLayoutElementRequest;
import ru.vsu.parking.parking.web.dto.ParkingLayoutElementResponse;
import ru.vsu.parking.parking.web.dto.UpdateParkingLayoutElementRequest;

import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParkingLayoutElementAdminService {

    private final ParkingLayoutElementRepository parkingLayoutElementRepository;
    private final ParkingLevelRepository parkingLevelRepository;

    @Transactional
    public ParkingLayoutElementResponse createElement(UUID parkingLevelId, CreateParkingLayoutElementRequest request) {
        ParkingLevel parkingLevel = parkingLevelRepository.findById(parkingLevelId)
                .orElseThrow(() -> new IllegalArgumentException("Parking level not found: " + parkingLevelId));

        OffsetDateTime now = OffsetDateTime.now();

        ParkingLayoutElement element = new ParkingLayoutElement();
        element.setId(UUID.randomUUID());
        element.setParkingLevel(parkingLevel);
        element.setElementType(request.elementType());
        element.setLabel(request.label());
        element.setX(request.x());
        element.setY(request.y());
        element.setDisplayWidth(request.displayWidth());
        element.setDisplayHeight(request.displayHeight());
        element.setRotationDeg(request.rotationDeg());
        element.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        element.setActive(request.active() == null || request.active());
        element.setCreatedAt(now);
        element.setUpdatedAt(now);

        ParkingLayoutElement savedElement = parkingLayoutElementRepository.save(element);

        log.info(
                "Parking layout element created: id={}, levelId={}, type={}, label={}",
                savedElement.getId(),
                parkingLevelId,
                savedElement.getElementType(),
                savedElement.getLabel()
        );

        return toElementResponse(savedElement);
    }

    @Transactional
    public ParkingLayoutElementResponse updateElement(UUID elementId, UpdateParkingLayoutElementRequest request) {
        ParkingLayoutElement element = parkingLayoutElementRepository.findById(elementId)
                .orElseThrow(() -> new IllegalArgumentException("Parking layout element not found: " + elementId));

        var oldElementType = element.getElementType();
        boolean oldActive = element.isActive();

        updateIfNotNull(request.elementType(), element::setElementType);
        updateIfNotNull(request.label(), element::setLabel);
        updateIfNotNull(request.x(), element::setX);
        updateIfNotNull(request.y(), element::setY);
        updateIfNotNull(request.displayWidth(), element::setDisplayWidth);
        updateIfNotNull(request.displayHeight(), element::setDisplayHeight);
        updateIfNotNull(request.rotationDeg(), element::setRotationDeg);
        updateIfNotNull(request.sortOrder(), element::setSortOrder);
        updateIfNotNull(request.active(), element::setActive);

        element.setUpdatedAt(OffsetDateTime.now());

        ParkingLayoutElement savedElement = parkingLayoutElementRepository.save(element);

        log.info(
                "Parking layout element updated: id={}, oldType={}, newType={}, oldActive={}, newActive={}",
                savedElement.getId(),
                oldElementType,
                savedElement.getElementType(),
                oldActive,
                savedElement.isActive()
        );

        return toElementResponse(savedElement);
    }

    @Transactional
    public void deleteElement(UUID elementId) {
        ParkingLayoutElement element = parkingLayoutElementRepository.findById(elementId)
                .orElseThrow(() -> new IllegalArgumentException("Parking layout element not found: " + elementId));

        parkingLayoutElementRepository.delete(element);

        log.info(
                "Parking layout element deleted: id={}, levelId={}, type={}",
                element.getId(),
                element.getParkingLevel().getId(),
                element.getElementType()
        );
    }

    private <T> void updateIfNotNull(T value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value);
        }
    }

    private ParkingLayoutElementResponse toElementResponse(ParkingLayoutElement element) {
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
