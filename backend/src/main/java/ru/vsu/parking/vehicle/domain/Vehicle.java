package ru.vsu.parking.vehicle.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.vsu.parking.user.domain.User;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "license_plate", nullable = false, length = 32)
    private String licensePlate;

    @Column(length = 128)
    private String brand;

    @Column(length = 128)
    private String model;

    @Column(name = "width_meters", nullable = false, precision = 8, scale = 3)
    private BigDecimal widthMeters;

    @Column(name = "length_meters", nullable = false, precision = 8, scale = 3)
    private BigDecimal lengthMeters;

    @Column(name = "height_meters", precision = 8, scale = 3)
    private BigDecimal heightMeters;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
