package ru.vsu.parking.parking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.vsu.parking.parking.domain.ParkingLot;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParkingLotRepository extends JpaRepository<ParkingLot, UUID> {

    List<ParkingLot> findAllByOrderByCodeAsc();

    List<ParkingLot> findByActiveTrueOrderByCodeAsc();

    @Query("""
            select lot
            from ParkingLot lot
            where lot.active = true
                and exists (
                    select access.id
                    from UserParkingLotAccess access
                    where access.user.id = :userId
                        and access.parkingLot.id = lot.id
                )
            order by lot.defaultLot desc, lot.code asc
            """)
    List<ParkingLot> findAccessibleActiveParkingLots(
            @Param("userId") UUID userId
    );

    Optional<ParkingLot> findByCodeAndActiveTrue(String code);

    Optional<ParkingLot> findByDefaultLotTrueAndActiveTrue();

    List<ParkingLot> findByDefaultLotTrue();
}
