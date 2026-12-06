package ru.vsu.parking.common.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class RussianLicensePlateValidatorTest {

    private final RussianLicensePlateValidator validator = new RussianLicensePlateValidator();

    @Test
    void acceptsRussianTypeOneLicensePlateWithExistingRegionCode() {
        assertThat(validator.isValid("A000AA36", null)).isTrue();
        assertThat(validator.isValid("A000AA136", null)).isTrue();
        assertThat(validator.isValid("А000АА36", null)).isTrue();
    }

    @Test
    void rejectsForbiddenLettersAndUnknownRegionCodes() {
        assertThat(validator.isValid("D000AA36", null)).isFalse();
        assertThat(validator.isValid("A000AA00", null)).isFalse();
        assertThat(validator.isValid("A000AA20", null)).isFalse();
        assertThat(validator.isValid("A000AA666", null)).isFalse();
    }

    @Test
    void normalizesAllowedCyrillicLettersToLatinLookalikes() {
        assertThat(RussianLicensePlateValidator.normalize("а123вс36")).isEqualTo("A123BC36");
    }
}
