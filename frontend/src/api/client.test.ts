import { describe, expect, it } from "vitest";
import { normalizeApiErrorMessage } from "./client";

describe("api client errors", () => {
  it("keeps Russian backend messages as is", () => {
    expect(normalizeApiErrorMessage(400, "Некорректные данные")).toBe("Некорректные данные");
  });

  it("translates common English backend messages", () => {
    expect(normalizeApiErrorMessage(401, "Invalid email or password")).toBe("Неверный email или пароль");
    expect(normalizeApiErrorMessage(409, "Parking spot is already reserved for selected period")).toBe(
      "Парковочное место уже занято на выбранный период"
    );
  });

  it("uses Russian status fallback for empty responses", () => {
    expect(normalizeApiErrorMessage(403)).toBe("Недостаточно прав для выполнения операции");
  });
});
