package ru.vsu.parking.auth.web.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class RegisterRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsValidRussianPhoneAndFullNameWithSurnameAndName() {
        RegisterRequest request = validRequest("Иванов Иван", "+7 (900) 000-00-00");

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsFullNameWithoutAtLeastTwoWords() {
        RegisterRequest request = validRequest("Легуенко", "+7 (900) 000-00-00");

        assertThat(violatedFields(request)).contains("fullName");
    }

    @Test
    void rejectsNonRussianPhoneFormat() {
        RegisterRequest request = validRequest("Иванов Иван", "+7 900 000-00-00");

        assertThat(violatedFields(request)).contains("phone");
    }

    private RegisterRequest validRequest(String fullName, String phone) {
        return new RegisterRequest(
                "teacher@vsu.ru",
                "StrongPassword123",
                fullName,
                phone,
                "ФКН",
                "TEACHER"
        );
    }

    private Set<String> violatedFields(RegisterRequest request) {
        return validator.validate(request)
                .stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }
}
