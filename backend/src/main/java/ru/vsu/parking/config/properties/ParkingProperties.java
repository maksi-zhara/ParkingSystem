package ru.vsu.parking.config.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.LocalTime;
import java.time.ZoneId;

@Validated
@ConfigurationProperties(prefix = "app.parking")
public record ParkingProperties(
        @NotBlank String defaultLotCode,
        @NotNull ZoneId timeZone,
        @Valid @NotNull WorkingHours workingHours
) {

    public record WorkingHours(
            @NotNull LocalTime start,
            @NotNull LocalTime end
    ) {

        @AssertTrue(message = "working-hours.start must be before working-hours.end")
        public boolean isValidPeriod() {
            return start != null && end != null && start.isBefore(end);
        }
    }
}
