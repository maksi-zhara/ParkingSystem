package ru.vsu.parking.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Documented
@Constraint(validatedBy = RussianLicensePlateValidator.class)
@Target({FIELD, PARAMETER})
@Retention(RUNTIME)
public @interface RussianLicensePlate {

    String message() default "формат должен быть A000AA36, регион должен существовать";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
