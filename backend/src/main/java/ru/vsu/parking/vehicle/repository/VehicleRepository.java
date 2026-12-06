package ru.vsu.parking.vehicle.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.vsu.parking.vehicle.domain.Vehicle;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    List<Vehicle> findByUserIdAndActiveTrueOrderByCreatedAtDesc(UUID userId);

    List<Vehicle> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<Vehicle> findByIdAndUserIdAndActiveTrue(UUID id, UUID userId);

    Optional<Vehicle> findByIdAndUserId(UUID id, UUID userId);

    boolean existsByUserIdAndLicensePlateIgnoreCase(UUID userId, String licensePlate);
}
