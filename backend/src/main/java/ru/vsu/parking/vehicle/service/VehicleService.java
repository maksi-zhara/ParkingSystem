package ru.vsu.parking.vehicle.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.common.validation.RussianLicensePlateValidator;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.user.repository.UserRepository;
import ru.vsu.parking.vehicle.domain.Vehicle;
import ru.vsu.parking.vehicle.repository.VehicleRepository;
import ru.vsu.parking.vehicle.web.dto.CreateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.UpdateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.VehicleResponse;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<VehicleResponse> getCurrentUserVehicles(UUID userId) {
        return vehicleRepository.findByUserIdAndActiveTrueOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toVehicleResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> getUserVehicles(UUID userId) {
        return vehicleRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toVehicleResponse)
                .toList();
    }

    @Transactional
    public VehicleResponse createVehicle(UUID userId, CreateVehicleRequest request) {
        String licensePlate = RussianLicensePlateValidator.normalize(request.licensePlate());
        validateLicensePlateIsUnique(userId, licensePlate);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        OffsetDateTime now = OffsetDateTime.now();

        Vehicle vehicle = new Vehicle();
        vehicle.setId(UUID.randomUUID());
        vehicle.setUser(user);
        vehicle.setLicensePlate(licensePlate);
        vehicle.setWidthMeters(request.widthMeters());
        vehicle.setLengthMeters(request.lengthMeters());
        vehicle.setHeightMeters(request.heightMeters());
        vehicle.setActive(true);
        vehicle.setCreatedAt(now);
        vehicle.setUpdatedAt(now);

        Vehicle savedVehicle = vehicleRepository.save(vehicle);

        log.info(
                "Vehicle created: userId={}, vehicleId={}, licensePlate={}",
                userId,
                savedVehicle.getId(),
                savedVehicle.getLicensePlate()
        );

        return toVehicleResponse(savedVehicle);
    }

    @Transactional
    public VehicleResponse updateVehicle(UUID userId, UUID vehicleId, UpdateVehicleRequest request) {
        Vehicle vehicle = findActiveUserVehicle(userId, vehicleId);
        return updateVehicle(vehicle, userId, request);
    }

    @Transactional
    public VehicleResponse updateUserVehicle(UUID userId, UUID vehicleId, UpdateVehicleRequest request) {
        Vehicle vehicle = findUserVehicle(userId, vehicleId);
        return updateVehicle(vehicle, userId, request);
    }

    private VehicleResponse updateVehicle(Vehicle vehicle, UUID userId, UpdateVehicleRequest request) {

        String oldLicensePlate = vehicle.getLicensePlate();
        String newLicensePlate = RussianLicensePlateValidator.normalize(request.licensePlate());
        if (newLicensePlate != null && !newLicensePlate.equalsIgnoreCase(oldLicensePlate)) {
            validateLicensePlateIsUnique(userId, newLicensePlate);
        }

        updateIfNotNull(newLicensePlate, vehicle::setLicensePlate);
        updateIfNotNull(request.widthMeters(), vehicle::setWidthMeters);
        updateIfNotNull(request.lengthMeters(), vehicle::setLengthMeters);
        updateIfNotNull(request.heightMeters(), vehicle::setHeightMeters);
        vehicle.setUpdatedAt(OffsetDateTime.now());

        Vehicle savedVehicle = vehicleRepository.save(vehicle);

        log.info(
                "Vehicle updated: userId={}, vehicleId={}, oldLicensePlate={}, newLicensePlate={}",
                userId,
                savedVehicle.getId(),
                oldLicensePlate,
                savedVehicle.getLicensePlate()
        );

        return toVehicleResponse(savedVehicle);
    }

    @Transactional
    public VehicleResponse deactivateVehicle(UUID userId, UUID vehicleId) {
        Vehicle vehicle = findActiveUserVehicle(userId, vehicleId);
        return deactivateVehicle(vehicle, userId);
    }

    @Transactional
    public VehicleResponse deactivateUserVehicle(UUID userId, UUID vehicleId) {
        Vehicle vehicle = findUserVehicle(userId, vehicleId);
        return deactivateVehicle(vehicle, userId);
    }

    private VehicleResponse deactivateVehicle(Vehicle vehicle, UUID userId) {
        vehicle.setActive(false);
        vehicle.setUpdatedAt(OffsetDateTime.now());

        Vehicle savedVehicle = vehicleRepository.save(vehicle);

        log.info("Vehicle deactivated: userId={}, vehicleId={}", userId, savedVehicle.getId());

        return toVehicleResponse(savedVehicle);
    }

    private Vehicle findActiveUserVehicle(UUID userId, UUID vehicleId) {
        return vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found: " + vehicleId));
    }

    private Vehicle findUserVehicle(UUID userId, UUID vehicleId) {
        return vehicleRepository.findByIdAndUserId(vehicleId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found: " + vehicleId));
    }

    private void validateLicensePlateIsUnique(UUID userId, String licensePlate) {
        if (vehicleRepository.existsByUserIdAndLicensePlateIgnoreCase(userId, licensePlate)) {
            throw new IllegalArgumentException("Vehicle with this license plate already exists");
        }
    }

    private <T> void updateIfNotNull(T value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value);
        }
    }

    private VehicleResponse toVehicleResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getLicensePlate(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getWidthMeters(),
                vehicle.getLengthMeters(),
                vehicle.getHeightMeters(),
                vehicle.isActive()
        );
    }
}
