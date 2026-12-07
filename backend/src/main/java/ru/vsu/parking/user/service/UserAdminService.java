package ru.vsu.parking.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vsu.parking.parking.domain.ParkingLot;
import ru.vsu.parking.parking.domain.UserParkingLotAccess;
import ru.vsu.parking.parking.repository.ParkingLotRepository;
import ru.vsu.parking.parking.repository.UserParkingLotAccessRepository;
import ru.vsu.parking.user.domain.User;
import ru.vsu.parking.user.repository.UserRepository;
import ru.vsu.parking.user.web.dto.AdminUserResponse;
import ru.vsu.parking.user.web.dto.UpdateUserParkingAccessRequest;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final UserRepository userRepository;
    private final ParkingLotRepository parkingLotRepository;
    private final UserParkingLotAccessRepository userParkingLotAccessRepository;

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getUsers() {
        return userRepository.findByActiveTrueOrderByFullNameAsc()
                .stream()
                .map(this::toAdminUserResponse)
                .toList();
    }

    @Transactional
    public AdminUserResponse updateUserParkingAccess(
            UUID adminUserId,
            UUID userId,
            UpdateUserParkingAccessRequest request
    ) {
        User user = userRepository.findByIdAndActiveTrue(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        User admin = userRepository.findById(adminUserId).orElse(null);
        List<UUID> parkingLotIds = request.parkingLotIds()
                .stream()
                .distinct()
                .toList();
        List<ParkingLot> parkingLots = parkingLotRepository.findAllById(parkingLotIds);

        if (parkingLots.size() != new HashSet<>(parkingLotIds).size()) {
            throw new IllegalArgumentException("Some parking lots were not found");
        }

        OffsetDateTime now = OffsetDateTime.now();

        userParkingLotAccessRepository.deleteByUserId(userId);
        parkingLots.stream()
                .map(parkingLot -> createAccess(user, parkingLot, admin, now))
                .forEach(userParkingLotAccessRepository::save);

        log.info(
                "User parking access updated: userId={}, adminUserId={}, parkingLotIds={}",
                userId,
                adminUserId,
                parkingLotIds
        );

        return toAdminUserResponse(user);
    }

    private UserParkingLotAccess createAccess(
            User user,
            ParkingLot parkingLot,
            User admin,
            OffsetDateTime createdAt
    ) {
        UserParkingLotAccess access = new UserParkingLotAccess();
        access.setId(UUID.randomUUID());
        access.setUser(user);
        access.setParkingLot(parkingLot);
        access.setGrantedByUser(admin);
        access.setCreatedAt(createdAt);
        return access;
    }

    private AdminUserResponse toAdminUserResponse(User user) {
        List<UUID> parkingLotIds = userParkingLotAccessRepository.findByUserId(user.getId())
                .stream()
                .map(access -> access.getParkingLot().getId())
                .toList();
        List<String> roles = user.getRoles()
                .stream()
                .filter(role -> role.isActive())
                .map(role -> role.getCode())
                .sorted()
                .toList();

        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                roles,
                parkingLotIds
        );
    }
}
