package ru.vsu.parking.user.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.vsu.parking.parking.domain.ParkingLot;
import ru.vsu.parking.parking.domain.UserParkingLotAccess;
import ru.vsu.parking.parking.repository.ParkingLotRepository;
import ru.vsu.parking.parking.repository.UserParkingLotAccessRepository;
import ru.vsu.parking.user.domain.Role;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.user.repository.UserRepository;
import ru.vsu.parking.user.web.dto.AdminUserResponse;
import ru.vsu.parking.user.web.dto.UpdateUserParkingAccessRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class UserAdminServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final ParkingLotRepository parkingLotRepository = mock(ParkingLotRepository.class);
    private final UserParkingLotAccessRepository userParkingLotAccessRepository =
            mock(UserParkingLotAccessRepository.class);
    private final UserAdminService service = new UserAdminService(
            userRepository,
            parkingLotRepository,
            userParkingLotAccessRepository
    );

    @Test
    void getUsersReturnsRolesAndParkingAccess() {
        UUID userId = UUID.randomUUID();
        UUID parkingLotId = UUID.randomUUID();
        User user = createUser(userId);
        user.getRoles().add(createRole("TEACHER", true));
        user.getRoles().add(createRole("PARKING_ADMIN", false));
        UserParkingLotAccess access = createAccess(user, createParkingLot(parkingLotId));

        when(userRepository.findByActiveTrueOrderByFullNameAsc()).thenReturn(List.of(user));
        when(userParkingLotAccessRepository.findByUserId(userId)).thenReturn(List.of(access));

        List<AdminUserResponse> response = service.getUsers();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).id()).isEqualTo(userId);
        assertThat(response.get(0).roles()).containsExactly("TEACHER");
        assertThat(response.get(0).parkingLotIds()).containsExactly(parkingLotId);
    }

    @Test
    void updateUserParkingAccessReplacesAccessList() {
        UUID adminId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID firstParkingLotId = UUID.randomUUID();
        UUID secondParkingLotId = UUID.randomUUID();
        User admin = createUser(adminId);
        User user = createUser(userId);
        ParkingLot firstParkingLot = createParkingLot(firstParkingLotId);
        ParkingLot secondParkingLot = createParkingLot(secondParkingLotId);

        when(userRepository.findByIdAndActiveTrue(userId)).thenReturn(Optional.of(user));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(parkingLotRepository.findAllById(List.of(firstParkingLotId, secondParkingLotId)))
                .thenReturn(List.of(firstParkingLot, secondParkingLot));
        when(userParkingLotAccessRepository.findByUserId(userId)).thenReturn(List.of());

        AdminUserResponse response = service.updateUserParkingAccess(
                adminId,
                userId,
                new UpdateUserParkingAccessRequest(List.of(firstParkingLotId, firstParkingLotId, secondParkingLotId))
        );

        ArgumentCaptor<UserParkingLotAccess> accessCaptor = ArgumentCaptor.forClass(UserParkingLotAccess.class);
        verify(userParkingLotAccessRepository).deleteByUserId(userId);
        verify(userParkingLotAccessRepository, times(2)).save(accessCaptor.capture());
        assertThat(accessCaptor.getAllValues())
                .extracting(access -> access.getParkingLot().getId())
                .containsExactlyInAnyOrder(firstParkingLotId, secondParkingLotId);
        assertThat(accessCaptor.getAllValues())
                .allSatisfy(access -> assertThat(access.getGrantedByUser()).isSameAs(admin));
        assertThat(response.id()).isEqualTo(userId);
    }

    @Test
    void updateUserParkingAccessRejectsUnknownParkingLot() {
        UUID adminId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID parkingLotId = UUID.randomUUID();
        User user = createUser(userId);

        when(userRepository.findByIdAndActiveTrue(userId)).thenReturn(Optional.of(user));
        when(parkingLotRepository.findAllById(List.of(parkingLotId))).thenReturn(List.of());

        assertThatThrownBy(() -> service.updateUserParkingAccess(
                adminId,
                userId,
                new UpdateUserParkingAccessRequest(List.of(parkingLotId))
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Some parking lots were not found");

        verify(userParkingLotAccessRepository, never()).deleteByUserId(userId);
        verify(userParkingLotAccessRepository, never()).save(any(UserParkingLotAccess.class));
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

    private Role createRole(String code, boolean active) {
        Role role = new Role();
        role.setId(UUID.randomUUID());
        role.setCode(code);
        role.setName(code);
        role.setActive(active);
        role.setCreatedAt(OffsetDateTime.now().minusDays(1));
        role.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return role;
    }

    private ParkingLot createParkingLot(UUID parkingLotId) {
        ParkingLot parkingLot = new ParkingLot();
        parkingLot.setId(parkingLotId);
        parkingLot.setCode("VSU_MAIN");
        parkingLot.setName("Парковка ВГУ");
        parkingLot.setActive(true);
        parkingLot.setDefaultLot(true);
        parkingLot.setCreatedAt(OffsetDateTime.now().minusDays(1));
        parkingLot.setUpdatedAt(OffsetDateTime.now().minusDays(1));
        return parkingLot;
    }

    private UserParkingLotAccess createAccess(User user, ParkingLot parkingLot) {
        UserParkingLotAccess access = new UserParkingLotAccess();
        access.setId(UUID.randomUUID());
        access.setUser(user);
        access.setParkingLot(parkingLot);
        access.setCreatedAt(OffsetDateTime.now().minusDays(1));
        return access;
    }
}
