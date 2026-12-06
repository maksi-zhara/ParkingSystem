package ru.vsu.parking.parking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "parking_spots")
public class ParkingSpot {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parking_level_id", nullable = false)
    private ParkingLevel parkingLevel;

    @Column(nullable = false, length = 64)
    private String code;

    @Column(name = "zone_code", length = 64)
    private String zoneCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "spot_type", nullable = false, length = 32)
    private SpotType spotType;

    @Enumerated(EnumType.STRING)
    @Column(name = "placement_type", nullable = false, length = 32)
    private PlacementType placementType;

    @Column(name = "width_meters", nullable = false, precision = 8, scale = 3)
    private BigDecimal widthMeters;

    @Column(name = "length_meters", nullable = false, precision = 8, scale = 3)
    private BigDecimal lengthMeters;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal x;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal y;

    @Column(name = "display_width", nullable = false, precision = 10, scale = 3)
    private BigDecimal displayWidth;

    @Column(name = "display_height", nullable = false, precision = 10, scale = 3)
    private BigDecimal displayHeight;

    @Column(name = "rotation_deg", nullable = false, precision = 8, scale = 3)
    private BigDecimal rotationDeg;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
