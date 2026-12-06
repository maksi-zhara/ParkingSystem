package ru.vsu.parking.auth.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotBlank
        @Size(min = 8, max = 128)
        String password,

        @NotBlank
        @Size(max = 255)
        @Pattern(
                regexp = "^\\s*[A-Za-zА-Яа-яЁё]+(?:-[A-Za-zА-Яа-яЁё]+)?(?:\\s+[A-Za-zА-Яа-яЁё]+(?:-[A-Za-zА-Яа-яЁё]+)?)+\\s*$",
                message = "укажите минимум фамилию и имя"
        )
        String fullName,

        @Size(max = 64)
        @Pattern(
                regexp = "^\\+7 \\(\\d{3}\\) \\d{3}-\\d{2}-\\d{2}$",
                message = "формат должен быть +7 (999) 123-45-67"
        )
        String phone,

        @Size(max = 255)
        String department,

        @NotBlank
        @Pattern(regexp = "TEACHER|TECHNICAL_STAFF")
        String roleCode
) {
}
