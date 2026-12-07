export function toOffsetDateTime(datetimeLocal: string): string {
  const [datePart, timePart] = datetimeLocal.split("T");
  const [year, month, day] = datePart.split("-").map(Number);
  const [hour, minute] = timePart.split(":").map(Number);
  const date = new Date(year, month - 1, day, hour, minute, 0);
  const offsetMinutes = -date.getTimezoneOffset();
  const sign = offsetMinutes >= 0 ? "+" : "-";
  const absoluteOffset = Math.abs(offsetMinutes);
  const offsetHours = String(Math.floor(absoluteOffset / 60)).padStart(2, "0");
  const offsetRemainder = String(absoluteOffset % 60).padStart(2, "0");

  return `${datePart}T${timePart}:00${sign}${offsetHours}:${offsetRemainder}`;
}

export function defaultPeriod(): { startsAt: string; endsAt: string } {
  const startsAt = roundUpToNextHour(new Date());

  if (startsAt.getHours() < 9) {
    startsAt.setHours(9, 0, 0, 0);
  }

  if (startsAt.getHours() >= 20) {
    startsAt.setDate(startsAt.getDate() + 1);
    startsAt.setHours(9, 0, 0, 0);
  }

  const endsAt = new Date(startsAt);
  endsAt.setHours(startsAt.getHours() + 3, startsAt.getMinutes(), 0, 0);

  if (endsAt.getDate() !== startsAt.getDate() || endsAt.getHours() > 20) {
    endsAt.setFullYear(startsAt.getFullYear(), startsAt.getMonth(), startsAt.getDate());
    endsAt.setHours(20, 0, 0, 0);
  }

  return {
    startsAt: formatDateTimeLocal(startsAt),
    endsAt: formatDateTimeLocal(endsAt)
  };
}

export function minimumReservationDateTimeLocal(now = new Date()): string {
  const minimum = new Date(now);
  minimum.setSeconds(0, 0);
  minimum.setMinutes(minimum.getMinutes() + 1);

  return formatDateTimeLocal(minimum);
}

interface ReservationPeriodValidationOptions {
  now?: Date;
  unchangedPastStartsAt?: string;
}

export function reservationPeriodError(
  startsAt: string,
  endsAt: string,
  options: ReservationPeriodValidationOptions = {}
): string | undefined {
  if (!startsAt || !endsAt) {
    return "Выберите начало и окончание бронирования";
  }

  const startDate = parseDateTimeLocal(startsAt);
  const endDate = parseDateTimeLocal(endsAt);

  if (startDate >= endDate) {
    return "Начало периода должно быть раньше окончания";
  }

  const now = options.now ?? new Date();
  const unchangedPastStart = options.unchangedPastStartsAt === startsAt;

  if (!unchangedPastStart && startDate <= now) {
    return "Нельзя выбрать время, которое уже прошло";
  }

  if (endDate <= now) {
    return "Окончание брони должно быть позже текущего времени";
  }

  return undefined;
}

export function formatDateTime(value: string): string {
  return new Intl.DateTimeFormat("ru-RU", {
    dateStyle: "short",
    timeStyle: "short"
  }).format(new Date(value));
}

export function toDateTimeLocalValue(value: string): string {
  return formatDateTimeLocal(new Date(value));
}

function roundUpToNextHour(date: Date): Date {
  const copy = new Date(date);
  copy.setHours(copy.getHours() + 1, 0, 0, 0);

  return copy;
}

function parseDateTimeLocal(value: string): Date {
  const [datePart, timePart] = value.split("T");
  const [year, month, day] = datePart.split("-").map(Number);
  const [hour, minute] = timePart.split(":").map(Number);

  return new Date(year, month - 1, day, hour, minute, 0, 0);
}

function formatDateTimeLocal(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  const hours = String(date.getHours()).padStart(2, "0");
  const minutes = String(date.getMinutes()).padStart(2, "0");

  return `${year}-${month}-${day}T${hours}:${minutes}`;
}
