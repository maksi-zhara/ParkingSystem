package ru.vsu.parking.reservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import ru.vsu.parking.reservation.domain.Reservation;
import ru.vsu.parking.reservation.domain.ReservationStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    boolean existsByParkingSpotId(UUID parkingSpotId);

    List<Reservation> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    List<Reservation> findByUserIdAndStatusAndEndsAtAfterOrderByStartsAtAsc(
            UUID userId,
            ReservationStatus status,
            OffsetDateTime now
    );

    List<Reservation> findByUserIdAndStatusAndEndsAtLessThanEqual(
            UUID userId,
            ReservationStatus status,
            OffsetDateTime now
    );

    Optional<Reservation> findByIdAndUserIdAndStatus(UUID id, UUID userId, ReservationStatus status);

    boolean existsByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
            UUID parkingSpotId,
            ReservationStatus status,
            OffsetDateTime requestedEnd,
            OffsetDateTime requestedStart
    );

    Optional<Reservation> findFirstByParkingSpotIdAndStatusAndStartsAtLessThanAndEndsAtGreaterThanOrderByStartsAtAsc(
            UUID parkingSpotId,
            ReservationStatus status,
            OffsetDateTime requestedEnd,
            OffsetDateTime requestedStart
    );

    @Query("""
            select reservation.parkingSpot.id
            from Reservation reservation
            where reservation.parkingSpot.parkingLevel.id = :parkingLevelId
                and reservation.status = :status
                and reservation.startsAt < :requestedEnd
                and reservation.endsAt > :requestedStart
            """)
    List<UUID> findOccupiedParkingSpotIds(
            @Param("parkingLevelId") UUID parkingLevelId,
            @Param("status") ReservationStatus status,
            @Param("requestedEnd") OffsetDateTime requestedEnd,
            @Param("requestedStart") OffsetDateTime requestedStart
    );

    @Query("""
            select count(reservation) > 0
            from Reservation reservation
            where reservation.parkingSpot.id = :parkingSpotId
                and reservation.status = :status
                and reservation.id <> :excludedReservationId
                and reservation.startsAt < :requestedEnd
                and reservation.endsAt > :requestedStart
            """)
    boolean existsOverlappingReservationExcludingId(
            @Param("parkingSpotId") UUID parkingSpotId,
            @Param("status") ReservationStatus status,
            @Param("excludedReservationId") UUID excludedReservationId,
            @Param("requestedEnd") OffsetDateTime requestedEnd,
            @Param("requestedStart") OffsetDateTime requestedStart
    );
}
