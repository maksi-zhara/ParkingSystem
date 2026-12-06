package ru.vsu.parking.vehicle.service;

import org.junit.jupiter.api.Test;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.user.repository.UserRepository;
import ru.vsu.parking.vehicle.domain.Vehicle;
import ru.vsu.parking.vehicle.repository.VehicleRepository;
import ru.vsu.parking.vehicle.web.dto.CreateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.UpdateVehicleRequest;
import ru.vsu.parking.vehicle.web.dto.VehicleResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class VehicleServiceTest {

    private final VehicleRepository vehicleRepository = mock(VehicleRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final VehicleService service = new VehicleService(vehicleRepository, userRepository);

    @Test
    void getCurrentUserVehiclesReturnsActiveVehiclesFromRepository() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle firstVehicle = createVehicle(UUID.randomUUID(), user, "A111AA36");
        Vehicle secondVehicle = createVehicle(UUID.randomUUID(), user, "B222BB36");

        when(vehicleRepository.findByUserIdAndActiveTrueOrderByCreatedAtDesc(userId))
                .thenReturn(List.of(firstVehicle, secondVehicle));

        List<VehicleResponse> response = service.getCurrentUserVehicles(userId);

        assertThat(response).hasSize(2);
        assertThat(response)
                .extracting(VehicleResponse::licensePlate)
                .containsExactly("A111AA36", "B222BB36");
    }

    @Test
    void getUserVehiclesReturnsAllVehiclesForAdminView() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle activeVehicle = createVehicle(UUID.randomUUID(), user, "A111AA36");
        Vehicle inactiveVehicle = createVehicle(UUID.randomUUID(), user, "B222BB36");
        inactiveVehicle.setActive(false);

        when(vehicleRepository.findByUserIdOrderByCreatedAtDesc(userId))
                .thenReturn(List.of(activeVehicle, inactiveVehicle));

        List<VehicleResponse> response = service.getUserVehicles(userId);

        assertThat(response).hasSize(2);
        assertThat(response)
                .extracting(VehicleResponse::active)
                .containsExactly(true, false);
    }

    @Test
    void createVehicleSavesOwnerDimensionsAndActiveFlag() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);

        when(vehicleRepository.existsByUserIdAndLicensePlateIgnoreCase(userId, "A111AA36"))
                .thenReturn(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateVehicleRequest request = new CreateVehicleRequest(
                "А111АА36",
                new BigDecimal("1.800"),
                new BigDecimal("4.410"),
                new BigDecimal("1.500")
        );

        VehicleResponse response = service.createVehicle(userId, request);

        assertThat(response.id()).isNotNull();
        assertThat(response.licensePlate()).isEqualTo("A111AA36");
        assertThat(response.widthMeters()).isEqualByComparingTo("1.800");
        assertThat(response.lengthMeters()).isEqualByComparingTo("4.410");
        assertThat(response.heightMeters()).isEqualByComparingTo("1.500");
        assertThat(response.active()).isTrue();

        verify(vehicleRepository).save(argThat(vehicle ->
                vehicle.getId() != null
                        && vehicle.getUser() == user
                        && vehicle.isActive()
                        && vehicle.getCreatedAt() != null
                        && vehicle.getUpdatedAt() != null
                        && vehicle.getLicensePlate().equals("A111AA36")
                        && vehicle.getWidthMeters().compareTo(new BigDecimal("1.800")) == 0
                        && vehicle.getLengthMeters().compareTo(new BigDecimal("4.410")) == 0
                        && vehicle.getHeightMeters().compareTo(new BigDecimal("1.500")) == 0
        ));
    }

    @Test
    void createVehicleThrowsWhenLicensePlateAlreadyExists() {
        UUID userId = UUID.randomUUID();

        when(vehicleRepository.existsByUserIdAndLicensePlateIgnoreCase(userId, "A111AA36"))
                .thenReturn(true);

        CreateVehicleRequest request = new CreateVehicleRequest(
                "A111AA36",
                new BigDecimal("1.800"),
                new BigDecimal("4.410"),
                null
        );

        assertThatThrownBy(() -> service.createVehicle(userId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("license plate already exists");

        verify(userRepository, never()).findById(any());
        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void updateVehicleUpdatesOnlyProvidedFields() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user, "A111AA36");
        OffsetDateTime oldUpdatedAt = vehicle.getUpdatedAt();

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(vehicleRepository.existsByUserIdAndLicensePlateIgnoreCase(userId, "B222BB36"))
                .thenReturn(false);
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);

        UpdateVehicleRequest request = new UpdateVehicleRequest(
                "B222BB36",
                null,
                new BigDecimal("4.690"),
                null
        );

        VehicleResponse response = service.updateVehicle(userId, vehicleId, request);

        assertThat(response.id()).isEqualTo(vehicleId);
        assertThat(response.licensePlate()).isEqualTo("B222BB36");
        assertThat(response.brand()).isEqualTo("Lada");
        assertThat(response.model()).isEqualTo("Vesta");
        assertThat(response.widthMeters()).isEqualByComparingTo("1.800");
        assertThat(response.lengthMeters()).isEqualByComparingTo("4.690");
        assertThat(response.heightMeters()).isEqualByComparingTo("1.500");
        assertThat(vehicle.getUpdatedAt()).isAfter(oldUpdatedAt);

        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void updateVehicleThrowsWhenNewLicensePlateAlreadyExists() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user, "A111AA36");

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(vehicleRepository.existsByUserIdAndLicensePlateIgnoreCase(userId, "B222BB36"))
                .thenReturn(true);

        UpdateVehicleRequest request = new UpdateVehicleRequest(
                "B222BB36",
                null,
                null,
                null
        );

        assertThatThrownBy(() -> service.updateVehicle(userId, vehicleId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("license plate already exists");

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void updateVehicleThrowsWhenVehicleNotFoundForUser() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.empty());

        UpdateVehicleRequest request = new UpdateVehicleRequest(
                null,
                null,
                null,
                null
        );

        assertThatThrownBy(() -> service.updateVehicle(userId, vehicleId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Vehicle not found");
    }

    @Test
    void updateUserVehicleAllowsAdminToEditInactiveVehicle() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user, "A111AA36");
        vehicle.setActive(false);

        when(vehicleRepository.findByIdAndUserId(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);

        UpdateVehicleRequest request = new UpdateVehicleRequest(
                null,
                new BigDecimal("1.900"),
                null,
                null
        );

        VehicleResponse response = service.updateUserVehicle(userId, vehicleId, request);

        assertThat(response.widthMeters()).isEqualByComparingTo("1.900");
        assertThat(response.active()).isFalse();
        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void deactivateVehicleMarksVehicleInactive() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        User user = createUser(userId);
        Vehicle vehicle = createVehicle(vehicleId, user, "A111AA36");
        OffsetDateTime oldUpdatedAt = vehicle.getUpdatedAt();

        when(vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId))
                .thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);

        VehicleResponse response = service.deactivateVehicle(userId, vehicleId);

        assertThat(response.id()).isEqualTo(vehicleId);
        assertThat(response.active()).isFalse();
        assertThat(vehicle.isActive()).isFalse();
        assertThat(vehicle.getUpdatedAt()).isAfter(oldUpdatedAt);

        verify(vehicleRepository).save(vehicle);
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

    private Vehicle createVehicle(UUID vehicleId, User user, String licensePlate) {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(vehicleId);
        vehicle.setUser(user);
        vehicle.setLicensePlate(licensePlate);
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
}
