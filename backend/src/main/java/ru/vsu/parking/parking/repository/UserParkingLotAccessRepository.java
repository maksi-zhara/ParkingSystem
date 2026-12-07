package ru.vsu.parking.parking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.vsu.parking.parking.domain.UserParkingLotAccess;

import java.util.List;
import java.util.UUID;

public interface UserParkingLotAccessRepository extends JpaRepository<UserParkingLotAccess, UUID> {

    boolean existsByUserIdAndParkingLotId(UUID userId, UUID parkingLotId);

    List<UserParkingLotAccess> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
