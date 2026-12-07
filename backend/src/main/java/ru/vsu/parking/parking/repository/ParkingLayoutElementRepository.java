package ru.vsu.parking.parking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.vsu.parking.parking.domain.ParkingLayoutElement;

import java.util.List;
import java.util.UUID;

public interface ParkingLayoutElementRepository extends JpaRepository<ParkingLayoutElement, UUID> {

    boolean existsByParkingLevelId(UUID parkingLevelId);

    List<ParkingLayoutElement> findByParkingLevelIdAndActiveTrueOrderBySortOrderAscLabelAsc(UUID parkingLevelId);

    List<ParkingLayoutElement> findByParkingLevelIdOrderBySortOrderAscLabelAsc(UUID parkingLevelId);
}
