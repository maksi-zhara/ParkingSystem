package ru.vsu.parking.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class RussianLicensePlateValidator implements ConstraintValidator<RussianLicensePlate, String> {

    private static final Pattern TYPE_1_PATTERN = Pattern.compile("^[ABEKMHOPCTYX]\\d{3}[ABEKMHOPCTYX]{2}\\d{2,3}$");
    private static final Map<Character, Character> CYRILLIC_TO_LATIN = Map.ofEntries(
            Map.entry('А', 'A'),
            Map.entry('В', 'B'),
            Map.entry('Е', 'E'),
            Map.entry('К', 'K'),
            Map.entry('М', 'M'),
            Map.entry('Н', 'H'),
            Map.entry('О', 'O'),
            Map.entry('Р', 'P'),
            Map.entry('С', 'C'),
            Map.entry('Т', 'T'),
            Map.entry('У', 'Y'),
            Map.entry('Х', 'X')
    );
    private static final Set<String> RUSSIAN_REGION_CODES = Stream.concat(
            IntStream.rangeClosed(1, 99)
                    .mapToObj(code -> "%02d".formatted(code))
                    .filter(code -> !"20".equals(code)),
            Stream.of(
                    "101", "102", "103", "109", "111", "113", "116", "118",
                    "121", "122", "123", "124", "125", "126", "130", "134",
                    "136", "138", "142", "147", "150", "152", "154", "155",
                    "156", "158", "159", "161", "163", "164", "171", "172",
                    "173", "174", "176", "177", "178", "180", "181", "184",
                    "185", "186", "190", "193", "196", "197", "198", "199",
                    "702", "716", "750", "752", "754", "761", "763", "774",
                    "777", "790", "797", "799", "977"
            )
    ).collect(Collectors.toUnmodifiableSet());

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        String normalizedValue = normalize(value);
        if (!TYPE_1_PATTERN.matcher(normalizedValue).matches()) {
            return false;
        }

        return RUSSIAN_REGION_CODES.contains(normalizedValue.substring(6));
    }

    public static String normalize(String value) {
        if (value == null) {
            return null;
        }

        String uppercaseValue = value.trim().toUpperCase(Locale.ROOT);
        StringBuilder normalizedValue = new StringBuilder(uppercaseValue.length());

        for (int i = 0; i < uppercaseValue.length(); i++) {
            char current = uppercaseValue.charAt(i);
            normalizedValue.append(CYRILLIC_TO_LATIN.getOrDefault(current, current));
        }

        return normalizedValue.toString();
    }
}
