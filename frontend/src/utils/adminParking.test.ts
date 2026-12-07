import { describe, expect, it } from "vitest";
import {
  createEmptyLayoutElementForm,
  createLotForm,
  createEmptySpotForm,
  toParkingLayoutElementRequest,
  toParkingLotRequest,
  toParkingLevelRequest,
  toParkingSpotRequest,
  validateLayoutElementForm,
  validateLotForm,
  validateLevelForm,
  validateSpotForm
} from "./adminParking";

describe("admin parking utils", () => {
  it("creates a parking lot form from API data", () => {
    expect(
      createLotForm({
        id: "lot-id",
        code: "VSU_MAIN",
        name: "Парковка ВГУ",
        address: undefined,
        defaultLot: true,
        active: true
      })
    ).toEqual({
      code: "VSU_MAIN",
      name: "Парковка ВГУ",
      address: "",
      defaultLot: true,
      active: true
    });
  });

  it("validates required parking lot fields", () => {
    expect(
      validateLotForm({
        code: "",
        name: "",
        address: "",
        defaultLot: false,
        active: true
      })
    ).toEqual(["Укажите код парковки", "Укажите название парковки"]);
  });

  it("normalizes parking lot request strings", () => {
    expect(
      toParkingLotRequest({
        code: " UNDERGROUND_TEST ",
        name: " Подземная парковка ",
        address: " ",
        defaultLot: false,
        active: true
      })
    ).toEqual({
      code: "UNDERGROUND_TEST",
      name: "Подземная парковка",
      address: undefined,
      defaultLot: false,
      active: true
    });
  });

  it("creates a new spot in the center of the selected level", () => {
    const form = createEmptySpotForm({
      id: "level-id",
      code: "GROUND",
      name: "Наземный уровень",
      levelType: "SURFACE",
      sortOrder: 0,
      schemeWidth: 1200,
      schemeHeight: 800,
      active: true,
      spots: [],
      elements: []
    });

    expect(form.x).toBe(600);
    expect(form.y).toBe(400);
    expect(form.active).toBe(true);
  });

  it("validates required level fields and dimensions", () => {
    expect(
      validateLevelForm({
        code: "",
        name: "",
        levelType: "SURFACE",
        sortOrder: -1,
        schemeWidth: 0,
        schemeHeight: 0,
        backgroundImageUrl: "",
        active: true
      })
    ).toEqual([
      "Укажите код уровня",
      "Укажите название уровня",
      "Ширина схемы должна быть больше 0",
      "Высота схемы должна быть больше 0",
      "Порядок уровня должен быть не меньше 0"
    ]);
  });

  it("normalizes optional strings when creating requests", () => {
    expect(
      toParkingLevelRequest({
        code: " GROUND ",
        name: " Наземный уровень ",
        levelType: "SURFACE",
        sortOrder: 0,
        schemeWidth: 1000,
        schemeHeight: 700,
        backgroundImageUrl: " ",
        active: true
      })
    ).toMatchObject({
      code: "GROUND",
      name: "Наземный уровень",
      backgroundImageUrl: undefined
    });

    expect(
      toParkingSpotRequest({
        code: " A01 ",
        zoneCode: " ",
        spotType: "STANDARD",
        placementType: "PERPENDICULAR",
        widthMeters: 2.4,
        lengthMeters: 6,
        x: 100,
        y: 200,
        displayWidth: 28,
        displayHeight: 64,
        rotationDeg: 0,
        active: true
      })
    ).toMatchObject({
      code: "A01",
      zoneCode: undefined
    });
  });

  it("validates required spot fields and dimensions", () => {
    expect(
      validateSpotForm({
        code: "",
        zoneCode: "",
        spotType: "STANDARD",
        placementType: "PERPENDICULAR",
        widthMeters: 0,
        lengthMeters: 0,
        x: Number.NaN,
        y: 10,
        displayWidth: 0,
        displayHeight: 0,
        rotationDeg: 0,
        active: true
      })
    ).toEqual([
      "Укажите код места",
      "Ширина места должна быть больше 0",
      "Длина места должна быть больше 0",
      "Ширина на схеме должна быть больше 0",
      "Высота на схеме должна быть больше 0",
      "Координаты и поворот должны быть числами"
    ]);
  });

  it("creates and validates layout element forms", () => {
    const form = createEmptyLayoutElementForm(
      {
        id: "level-id",
        code: "GROUND",
        name: "Наземный уровень",
        levelType: "SURFACE",
        sortOrder: 0,
        schemeWidth: 1200,
        schemeHeight: 800,
        active: true,
        spots: [],
        elements: []
      },
      "ENTRY"
    );

    expect(form).toMatchObject({
      elementType: "ENTRY",
      label: "Въезд",
      x: 600,
      y: 400,
      active: true
    });

    expect(
      validateLayoutElementForm({
        ...form,
        x: Number.NaN,
        displayWidth: 0,
        displayHeight: 0,
        sortOrder: -1
      })
    ).toEqual([
      "Ширина элемента на схеме должна быть больше 0",
      "Высота элемента на схеме должна быть больше 0",
      "Координаты и поворот элемента должны быть числами",
      "Порядок элемента должен быть не меньше 0"
    ]);
  });

  it("normalizes layout element requests", () => {
    expect(
      toParkingLayoutElementRequest({
        elementType: "ROAD",
        label: " ",
        x: 10,
        y: 20,
        displayWidth: 100,
        displayHeight: 20,
        rotationDeg: 0,
        sortOrder: 1,
        active: true
      })
    ).toMatchObject({
      elementType: "ROAD",
      label: undefined,
      sortOrder: 1
    });
  });
});
