const NAME_PART_PATTERN = /^[A-Za-zА-Яа-яЁё]+(?:-[A-Za-zА-Яа-яЁё]+)?$/;
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const RUSSIAN_PHONE_PATTERN = /^\+7 \(\d{3}\) \d{3}-\d{2}-\d{2}$/;
const RUSSIAN_LICENSE_PLATE_PATTERN = /^[ABEKMHOPCTYX]\d{3}[ABEKMHOPCTYX]{2}\d{2,3}$/;

const CYRILLIC_TO_LATIN: Record<string, string> = {
  А: "A",
  В: "B",
  Е: "E",
  К: "K",
  М: "M",
  Н: "H",
  О: "O",
  Р: "P",
  С: "C",
  Т: "T",
  У: "Y",
  Х: "X"
};

const EXTRA_RUSSIAN_REGION_CODES = [
  "101",
  "102",
  "103",
  "109",
  "111",
  "113",
  "116",
  "118",
  "121",
  "122",
  "123",
  "124",
  "125",
  "126",
  "130",
  "134",
  "136",
  "138",
  "142",
  "147",
  "150",
  "152",
  "154",
  "155",
  "156",
  "158",
  "159",
  "161",
  "163",
  "164",
  "171",
  "172",
  "173",
  "174",
  "176",
  "177",
  "178",
  "180",
  "181",
  "184",
  "185",
  "186",
  "190",
  "193",
  "196",
  "197",
  "198",
  "199",
  "702",
  "716",
  "750",
  "752",
  "754",
  "761",
  "763",
  "774",
  "777",
  "790",
  "797",
  "799",
  "977"
];

const RUSSIAN_REGION_CODES = new Set([
  ...Array.from({ length: 99 }, (_, index) => String(index + 1).padStart(2, "0")).filter((code) => code !== "20"),
  ...EXTRA_RUSSIAN_REGION_CODES
]);

export function formatRussianPhone(value: string): string {
  let digits = value.replace(/\D/g, "");

  if (digits.startsWith("8")) {
    digits = digits.slice(1);
  } else if (digits.startsWith("7")) {
    digits = digits.slice(1);
  }

  digits = digits.slice(0, 10);

  if (!digits) {
    return "";
  }

  const area = digits.slice(0, 3);
  const prefix = digits.slice(3, 6);
  const firstPair = digits.slice(6, 8);
  const secondPair = digits.slice(8, 10);

  let result = `+7 (${area}`;

  if (area.length === 3) {
    result += ")";
  }

  if (prefix) {
    result += ` ${prefix}`;
  }

  if (firstPair) {
    result += `-${firstPair}`;
  }

  if (secondPair) {
    result += `-${secondPair}`;
  }

  return result;
}

export function normalizeRussianLicensePlate(value: string): string {
  return value
    .trim()
    .toUpperCase()
    .split("")
    .map((character) => CYRILLIC_TO_LATIN[character] ?? character)
    .join("");
}

export function validateEmail(value: string): string | undefined {
  if (!value.trim()) {
    return "Введите email";
  }

  return EMAIL_PATTERN.test(value.trim()) ? undefined : "Введите корректный email";
}

export function validatePassword(value: string, isRegister: boolean): string | undefined {
  if (!value) {
    return "Введите пароль";
  }

  if (isRegister && value.length < 8) {
    return "Пароль должен быть не короче 8 символов";
  }

  return undefined;
}

export function validateFullName(value: string): string | undefined {
  const parts = value.trim().split(/\s+/).filter(Boolean);

  if (parts.length < 2) {
    return "Укажите минимум фамилию и имя";
  }

  if (parts.some((part) => !NAME_PART_PATTERN.test(part))) {
    return "ФИО должно содержать только буквы и дефис внутри слова";
  }

  return undefined;
}

export function validateRussianPhone(value: string): string | undefined {
  if (!value.trim()) {
    return undefined;
  }

  return RUSSIAN_PHONE_PATTERN.test(value.trim()) ? undefined : "Формат телефона: +7 (999) 123-45-67";
}

export function validateRussianLicensePlate(value: string): string | undefined {
  const normalizedValue = normalizeRussianLicensePlate(value);

  if (!normalizedValue) {
    return "Введите госномер";
  }

  if (!RUSSIAN_LICENSE_PLATE_PATTERN.test(normalizedValue)) {
    return "Формат госномера: A000AA36. Допустимые буквы: А, В, Е, К, М, Н, О, Р, С, Т, У, Х";
  }

  if (!RUSSIAN_REGION_CODES.has(normalizedValue.slice(6))) {
    return "Такой код региона не используется в российских госномерах";
  }

  return undefined;
}

export function validatePositiveDimension(value: number | undefined, label: string): string | undefined {
  if (value === undefined || Number.isNaN(value)) {
    return `Укажите ${label.toLowerCase()}`;
  }

  return value > 0 ? undefined : `${label} должна быть больше 0`;
}
