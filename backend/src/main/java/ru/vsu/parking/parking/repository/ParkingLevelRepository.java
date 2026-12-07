package ru.vsu.parking.parking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.vsu.parking.parking.domain.ParkingLevel;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParkingLevelRepository extends JpaRepository<ParkingLevel, UUID> {

    boolean existsByParkingLotId(UUID parkingLotId);

    List<ParkingLevel> findByParkingLotIdOrderBySortOrderAsc(UUID parkingLotId);

    List<ParkingLevel> findByParkingLotIdAndActiveTrueOrderBySortOrderAsc(UUID parkingLotId);

    Optional<ParkingLevel> findByIdAndActiveTrue(UUID id);
}
