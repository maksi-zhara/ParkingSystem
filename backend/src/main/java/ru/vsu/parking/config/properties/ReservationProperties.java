package ru.vsu.parking.config.properties;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.reservations")
public record ReservationProperties(
        @Positive int historyLimit
) {
}
