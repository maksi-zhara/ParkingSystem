import { describe, expect, it, vi } from "vitest";
import {
  defaultPeriod,
  minimumReservationDateTimeLocal,
  reservationPeriodError,
  toDateTimeLocalValue,
  toOffsetDateTime
} from "./date";

describe("date utils", () => {
  it("keeps local date and time when converting datetime-local value", () => {
    const result = toOffsetDateTime("2026-05-25T09:00");

    expect(result).toMatch(/^2026-05-25T09:00:00[+-]\d{2}:\d{2}$/);
  });

  it("creates datetime-local values from API timestamps", () => {
    const result = toDateTimeLocalValue("2026-05-25T09:00:00+03:00");

    expect(result).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/);
  });

  it("creates a default period in the future during the working day", () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date(2026, 5, 3, 14, 35));

    expect(defaultPeriod()).toEqual({
      startsAt: "2026-06-03T15:00",
      endsAt: "2026-06-03T18:00"
    });

    vi.useRealTimers();
  });

  it("moves default period to the next day when the working day is over", () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date(2026, 5, 3, 19, 50));

    expect(defaultPeriod()).toEqual({
      startsAt: "2026-06-04T09:00",
      endsAt: "2026-06-04T12:00"
    });

    vi.useRealTimers();
  });

  it("formats the minimum reservation datetime as the next minute", () => {
    const now = new Date(2026, 5, 3, 14, 35, 20);

    expect(minimumReservationDateTimeLocal(now)).toBe("2026-06-03T14:36");
  });

  it("rejects reservation periods that start in the past", () => {
    const now = new Date(2026, 5, 3, 14, 35);

    expect(reservationPeriodError("2026-06-03T14:00", "2026-06-03T15:00", { now }))
      .toBe("Нельзя выбрать время, которое уже прошло");
  });

  it("allows unchanged past start when extending a still active reservation", () => {
    const now = new Date(2026, 5, 3, 14, 35);

    expect(reservationPeriodError("2026-06-03T14:00", "2026-06-03T16:00", {
      now,
      unchangedPastStartsAt: "2026-06-03T14:00"
    })).toBeUndefined();
  });
});
