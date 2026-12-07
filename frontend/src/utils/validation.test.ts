import { describe, expect, it } from "vitest";
import {
  formatRussianPhone,
  normalizeRussianLicensePlate,
  validateFullName,
  validateRussianLicensePlate,
  validateRussianPhone
} from "./validation";

describe("validation utils", () => {
  it("formats Russian phone numbers while the user types", () => {
    expect(formatRussianPhone("89001234567")).toBe("+7 (900) 123-45-67");
    expect(formatRussianPhone("+7 (900) 123")).toBe("+7 (900) 123");
  });

  it("validates full name as at least surname and name", () => {
    expect(validateFullName("Легуенко")).toBeDefined();
    expect(validateFullName("Легуенко Иван")).toBeUndefined();
  });

  it("validates Russian phone format", () => {
    expect(validateRussianPhone("+7 (900) 123-45-67")).toBeUndefined();
    expect(validateRussianPhone("+7 900 123-45-67")).toBeDefined();
  });

  it("normalizes and validates Russian license plates", () => {
    expect(normalizeRussianLicensePlate("а000аа36")).toBe("A000AA36");
    expect(validateRussianLicensePlate("A000AA36")).toBeUndefined();
    expect(validateRussianLicensePlate("D000AA36")).toBeDefined();
    expect(validateRussianLicensePlate("A000AA20")).toBeDefined();
    expect(validateRussianLicensePlate("A000AA666")).toBeDefined();
  });
});
