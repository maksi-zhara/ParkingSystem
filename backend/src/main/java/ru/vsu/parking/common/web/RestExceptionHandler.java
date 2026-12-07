package ru.vsu.parking.common.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.validation.FieldError;
import ru.vsu.parking.reservation.service.ReservationConflictException;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class RestExceptionHandler {

    private static final Map<String, String> FIELD_NAMES = Map.ofEntries(
            Map.entry("email", "Email"),
            Map.entry("password", "Пароль"),
            Map.entry("fullName", "ФИО"),
            Map.entry("phone", "Телефон"),
            Map.entry("department", "Подразделение"),
            Map.entry("roleCode", "Роль"),
            Map.entry("licensePlate", "Госномер"),
            Map.entry("widthMeters", "Ширина"),
            Map.entry("lengthMeters", "Длина"),
            Map.entry("heightMeters", "Высота"),
            Map.entry("vehicleId", "Автомобиль"),
            Map.entry("parkingLotIds", "Парковки"),
            Map.entry("parkingSpotId", "Парковочное место"),
            Map.entry("startsAt", "Начало бронирования"),
            Map.entry("endsAt", "Окончание бронирования"),
            Map.entry("cancelReason", "Причина отмены"),
            Map.entry("code", "Код"),
            Map.entry("name", "Название"),
            Map.entry("address", "Адрес"),
            Map.entry("levelType", "Тип уровня"),
            Map.entry("sortOrder", "Порядок"),
            Map.entry("schemeWidth", "Ширина схемы"),
            Map.entry("schemeHeight", "Высота схемы"),
            Map.entry("backgroundImageUrl", "Фоновое изображение"),
            Map.entry("spotType", "Тип места"),
            Map.entry("placementType", "Тип размещения"),
            Map.entry("x", "Координата X"),
            Map.entry("y", "Координата Y"),
            Map.entry("displayWidth", "Ширина на схеме"),
            Map.entry("displayHeight", "Высота на схеме"),
            Map.entry("rotationDeg", "Поворот")
    );

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleIllegalArgumentException(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        return toResponse(HttpStatus.BAD_REQUEST, translateBusinessMessage(exception.getMessage()), request);
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiErrorResponse handleIllegalStateException(
            IllegalStateException exception,
            HttpServletRequest request
    ) {
        log.error("Application state error: path={}, message={}", request.getRequestURI(), exception.getMessage(), exception);
        return toResponse(HttpStatus.INTERNAL_SERVER_ERROR, translateSystemMessage(exception.getMessage()), request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiErrorResponse handleBadCredentialsException(
            BadCredentialsException exception,
            HttpServletRequest request
    ) {
        return toResponse(HttpStatus.UNAUTHORIZED, "Неверный email или пароль", request);
    }

    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiErrorResponse handleAuthenticationException(
            AuthenticationException exception,
            HttpServletRequest request
    ) {
        return toResponse(HttpStatus.UNAUTHORIZED, "Требуется вход в систему", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiErrorResponse handleAccessDeniedException(
            AccessDeniedException exception,
            HttpServletRequest request
    ) {
        return toResponse(HttpStatus.FORBIDDEN, "Недостаточно прав для выполнения операции", request);
    }

    @ExceptionHandler(ReservationConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiErrorResponse handleReservationConflictException(
            ReservationConflictException exception,
            HttpServletRequest request
    ) {
        return toResponse(HttpStatus.CONFLICT, translateBusinessMessage(exception.getMessage()), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiErrorResponse handleDataIntegrityViolationException(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        log.warn("Data integrity violation: path={}, message={}", request.getRequestURI(), exception.getMostSpecificCause().getMessage());
        return toResponse(HttpStatus.CONFLICT, "Данные нарушают ограничение целостности. Проверьте, нет ли дубликатов или пересечений.", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleMethodArgumentNotValidException(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toFieldErrorMessage)
                .collect(Collectors.joining("; "));

        return toResponse(HttpStatus.BAD_REQUEST, "Некорректные данные: " + message, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleConstraintViolationException(
            ConstraintViolationException exception,
            HttpServletRequest request
    ) {
        String message = exception.getConstraintViolations()
                .stream()
                .map(violation -> translateFieldName(violation.getPropertyPath().toString()) + ": "
                        + translateValidationMessage(violation.getMessage()))
                .collect(Collectors.joining("; "));

        return toResponse(HttpStatus.BAD_REQUEST, "Некорректные параметры запроса: " + message, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleMissingServletRequestParameterException(
            MissingServletRequestParameterException exception,
            HttpServletRequest request
    ) {
        return toResponse(
                HttpStatus.BAD_REQUEST,
                "Не передан обязательный параметр: " + translateFieldName(exception.getParameterName()),
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleMethodArgumentTypeMismatchException(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request
    ) {
        return toResponse(
                HttpStatus.BAD_REQUEST,
                "Некорректный формат параметра: " + translateFieldName(exception.getName()),
                request
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleHttpMessageNotReadableException(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {
        return toResponse(HttpStatus.BAD_REQUEST, "Некорректный JSON в теле запроса", request);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiErrorResponse handleException(Exception exception, HttpServletRequest request) {
        log.error("Unhandled exception: path={}", request.getRequestURI(), exception);
        return toResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера", request);
    }

    private String toFieldErrorMessage(FieldError fieldError) {
        return translateFieldName(fieldError.getField()) + ": "
                + translateValidationMessage(fieldError.getDefaultMessage());
    }

    private String translateFieldName(String fieldName) {
        if (fieldName == null || fieldName.isBlank()) {
            return "Поле";
        }

        String simpleFieldName = fieldName.substring(fieldName.lastIndexOf('.') + 1);
        return FIELD_NAMES.getOrDefault(simpleFieldName, simpleFieldName);
    }

    private String translateValidationMessage(String message) {
        if (message == null || message.isBlank()) {
            return "некорректное значение";
        }

        return switch (message) {
            case "must not be blank" -> "обязательное поле";
            case "must not be null" -> "обязательное поле";
            case "must be a well-formed email address" -> "должен быть корректным email";
            case "must contain at least surname and name" -> "укажите минимум фамилию и имя";
            case "must match Russian phone format +7 (999) 123-45-67" -> "формат должен быть +7 (999) 123-45-67";
            case "must match Russian license plate format A000AA36 and contain an existing region code" ->
                    "формат должен быть A000AA36, регион должен существовать";
            default -> translateCommonValidationMessage(message);
        };
    }

    private String translateCommonValidationMessage(String message) {
        if (message.startsWith("size must be between")) {
            return "некорректная длина";
        }
        if (message.startsWith("must be greater than or equal to")) {
            return "значение должно быть больше 0";
        }
        if (message.startsWith("must match")) {
            return "некорректный формат";
        }

        return message;
    }

    private String translateBusinessMessage(String message) {
        if (message == null || message.isBlank()) {
            return "Некорректный запрос";
        }

        if (message.contains("User with this email already exists")) {
            return "Пользователь с таким email уже существует";
        }
        if (message.contains("Invalid email or password")) {
            return "Неверный email или пароль";
        }
        if (message.contains("Vehicle with this license plate already exists")) {
            return "Автомобиль с таким госномером уже добавлен";
        }
        if (message.contains("Vehicle not found")) {
            return "Автомобиль не найден";
        }
        if (message.contains("User not found")) {
            return "Пользователь не найден";
        }
        if (message.contains("Role not found")) {
            return "Роль не найдена";
        }
        if (message.contains("Parking lot not found")) {
            return "Парковка не найдена";
        }
        if (message.contains("No parking lots available for current user")) {
            return "Администратор еще не предоставил доступ к парковкам";
        }
        if (message.contains("Parking lot access denied")) {
            return "Нет доступа к выбранной парковке";
        }
        if (message.contains("Some parking lots were not found")) {
            return "Одна или несколько выбранных парковок не найдены";
        }
        if (message.contains("Parking level not found")) {
            return "Уровень парковки не найден";
        }
        if (message.contains("Parking spot not found")) {
            return "Парковочное место не найдено";
        }
        if (message.contains("Cannot delete default parking lot")) {
            return "Нельзя удалить парковку по умолчанию. Сначала назначьте другую парковку по умолчанию.";
        }
        if (message.contains("Cannot delete parking lot with levels")) {
            return "Нельзя удалить парковку, пока у нее есть уровни";
        }
        if (message.contains("Cannot delete parking level with spots")) {
            return "Нельзя удалить уровень, пока на нем есть парковочные места";
        }
        if (message.contains("Cannot delete parking spot with reservations")) {
            return "Нельзя удалить парковочное место, по которому уже есть бронирования. Отключите место вместо удаления.";
        }
        if (message.contains("Active reservation not found")) {
            return "Активная бронь не найдена";
        }
        if (message.contains("Reservation start must be before end")
                || message.contains("Availability period start must be before end")) {
            return "Начало периода должно быть раньше окончания";
        }
        if (message.contains("Reservation start must be in the future")) {
            return "Нельзя создать или перенести бронь на время, которое уже прошло";
        }
        if (message.contains("Reservation end must be in the future")) {
            return "Окончание брони должно быть позже текущего времени";
        }
        if (message.contains("Availability period start must be in the future")) {
            return "Нельзя проверить доступность на время, которое уже прошло";
        }
        if (message.contains("Reservation period must be within parking working hours")) {
            return message.replace(
                    "Reservation period must be within parking working hours",
                    "Период бронирования должен попадать в рабочее время парковки"
            );
        }
        if (message.contains("Availability period must be within parking working hours")) {
            return message.replace(
                    "Availability period must be within parking working hours",
                    "Период проверки доступности должен попадать в рабочее время парковки"
            );
        }
        if (message.contains("Parking spot does not fit selected vehicle dimensions")) {
            return "Парковочное место не подходит по габаритам выбранного автомобиля";
        }
        if (message.contains("Parking spot is already reserved for selected period")) {
            return "Парковочное место уже занято на выбранный период";
        }

        return message;
    }

    private String translateSystemMessage(String message) {
        if (message == null || message.isBlank()) {
            return "Ошибка конфигурации приложения";
        }
        if (message.contains("Default parking lot not found")) {
            return "Парковка по умолчанию не найдена";
        }
        if (message.contains("Parking admin role not found")) {
            return "Роль администратора парковки не найдена";
        }
        if (message.contains("Cannot encode JWT JSON") || message.contains("Cannot sign JWT")) {
            return "Не удалось сформировать токен авторизации";
        }

        return "Ошибка конфигурации приложения";
    }

    private ApiErrorResponse toResponse(HttpStatus status, String message, HttpServletRequest request) {
        return new ApiErrorResponse(
                OffsetDateTime.now(),
                status.value(),
                translateStatus(status),
                message,
                request.getRequestURI()
        );
    }

    private String translateStatus(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> "Некорректный запрос";
            case UNAUTHORIZED -> "Не авторизован";
            case FORBIDDEN -> "Доступ запрещен";
            case NOT_FOUND -> "Не найдено";
            case CONFLICT -> "Конфликт";
            case INTERNAL_SERVER_ERROR -> "Ошибка сервера";
            default -> status.getReasonPhrase();
        };
    }
}
