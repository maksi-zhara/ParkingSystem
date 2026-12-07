package ru.vsu.parking.parking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.vsu.parking.parking.domain.ParkingSpot;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParkingSpotRepository extends JpaRepository<ParkingSpot, UUID> {

    boolean existsByParkingLevelId(UUID parkingLevelId);

    List<ParkingSpot> findByParkingLevelIdAndActiveTrueOrderByCodeAsc(UUID parkingLevelId);

    List<ParkingSpot> findByParkingLevelIdOrderByCodeAsc(UUID parkingLevelId);

    Optional<ParkingSpot> findByIdAndActiveTrue(UUID id);
}
