import type {
  LayoutElementType,
  LevelType,
  ParkingLayoutElement,
  ParkingLayoutElementRequest,
  ParkingLot,
  ParkingLevel,
  ParkingLevelRequest,
  ParkingLotRequest,
  ParkingSpot,
  ParkingSpotRequest,
  PlacementType,
  SpotType
} from "../types";

export const LEVEL_TYPES: LevelType[] = ["SURFACE", "UNDERGROUND", "MULTI_LEVEL"];
export const SPOT_TYPES: SpotType[] = ["STANDARD", "LARGE", "BUS", "SERVICE"];
export const PLACEMENT_TYPES: PlacementType[] = ["PERPENDICULAR", "PARALLEL", "BUS", "SERVICE"];
export const LAYOUT_ELEMENT_TYPES: LayoutElementType[] = ["ROAD", "ENTRY", "EXIT", "GATE"];

export interface ParkingLotForm {
  code: string;
  name: string;
  address: string;
  defaultLot: boolean;
  active: boolean;
}

export interface ParkingLevelForm {
  code: string;
  name: string;
  levelType: LevelType;
  sortOrder: number;
  schemeWidth: number;
  schemeHeight: number;
  backgroundImageUrl: string;
  active: boolean;
}

export interface ParkingSpotForm {
  code: string;
  zoneCode: string;
  spotType: SpotType;
  placementType: PlacementType;
  widthMeters: number;
  lengthMeters: number;
  x: number;
  y: number;
  displayWidth: number;
  displayHeight: number;
  rotationDeg: number;
  active: boolean;
}

export interface ParkingLayoutElementForm {
  elementType: LayoutElementType;
  label: string;
  x: number;
  y: number;
  displayWidth: number;
  displayHeight: number;
  rotationDeg: number;
  sortOrder: number;
  active: boolean;
}

export function createEmptyLotForm(): ParkingLotForm {
  return {
    code: "",
    name: "",
    address: "",
    defaultLot: false,
    active: true
  };
}

export function createLotForm(lot: ParkingLot): ParkingLotForm {
  return {
    code: lot.code,
    name: lot.name,
    address: lot.address ?? "",
    defaultLot: lot.defaultLot,
    active: lot.active
  };
}

export function createEmptyLevelForm(nextSortOrder = 0): ParkingLevelForm {
  return {
    code: "",
    name: "",
    levelType: "SURFACE",
    sortOrder: nextSortOrder,
    schemeWidth: 1000,
    schemeHeight: 700,
    backgroundImageUrl: "",
    active: true
  };
}

export function createLevelForm(level: ParkingLevel): ParkingLevelForm {
  return {
    code: level.code,
    name: level.name,
    levelType: level.levelType,
    sortOrder: level.sortOrder,
    schemeWidth: Number(level.schemeWidth),
    schemeHeight: Number(level.schemeHeight),
    backgroundImageUrl: level.backgroundImageUrl ?? "",
    active: level.active
  };
}

export function createEmptySpotForm(level?: ParkingLevel): ParkingSpotForm {
  const schemeWidth = Number(level?.schemeWidth) || 1000;
  const schemeHeight = Number(level?.schemeHeight) || 700;

  return {
    code: "",
    zoneCode: "",
    spotType: "STANDARD",
    placementType: "PERPENDICULAR",
    widthMeters: 2.4,
    lengthMeters: 6,
    x: Math.round(schemeWidth / 2),
    y: Math.round(schemeHeight / 2),
    displayWidth: 28,
    displayHeight: 64,
    rotationDeg: 0,
    active: true
  };
}

export function createEmptyLayoutElementForm(
  level?: ParkingLevel,
  elementType: LayoutElementType = "ROAD"
): ParkingLayoutElementForm {
  const schemeWidth = Number(level?.schemeWidth) || 1000;
  const schemeHeight = Number(level?.schemeHeight) || 700;
  const roadLike = elementType === "ROAD";

  return {
    elementType,
    label: defaultLayoutElementLabel(elementType),
    x: Math.round(schemeWidth / 2),
    y: Math.round(schemeHeight / 2),
    displayWidth: roadLike ? 140 : 42,
    displayHeight: roadLike ? 22 : 28,
    rotationDeg: 0,
    sortOrder: level?.elements?.length ?? 0,
    active: true
  };
}

export function createSpotForm(spot: ParkingSpot): ParkingSpotForm {
  return {
    code: spot.code,
    zoneCode: spot.zoneCode ?? "",
    spotType: spot.spotType,
    placementType: spot.placementType,
    widthMeters: Number(spot.widthMeters),
    lengthMeters: Number(spot.lengthMeters),
    x: Number(spot.x),
    y: Number(spot.y),
    displayWidth: Number(spot.displayWidth),
    displayHeight: Number(spot.displayHeight),
    rotationDeg: Number(spot.rotationDeg),
    active: spot.active
  };
}

export function createLayoutElementForm(element: ParkingLayoutElement): ParkingLayoutElementForm {
  return {
    elementType: element.elementType,
    label: element.label ?? "",
    x: Number(element.x),
    y: Number(element.y),
    displayWidth: Number(element.displayWidth),
    displayHeight: Number(element.displayHeight),
    rotationDeg: Number(element.rotationDeg),
    sortOrder: Number(element.sortOrder),
    active: element.active
  };
}

export function validateLotForm(form: ParkingLotForm): string[] {
  const errors: string[] = [];

  if (!form.code.trim()) {
    errors.push("Укажите код парковки");
  }
  if (!form.name.trim()) {
    errors.push("Укажите название парковки");
  }

  return errors;
}

export function validateLevelForm(form: ParkingLevelForm): string[] {
  const errors: string[] = [];

  if (!form.code.trim()) {
    errors.push("Укажите код уровня");
  }
  if (!form.name.trim()) {
    errors.push("Укажите название уровня");
  }
  if (!isPositive(form.schemeWidth)) {
    errors.push("Ширина схемы должна быть больше 0");
  }
  if (!isPositive(form.schemeHeight)) {
    errors.push("Высота схемы должна быть больше 0");
  }
  if (form.sortOrder < 0 || Number.isNaN(form.sortOrder)) {
    errors.push("Порядок уровня должен быть не меньше 0");
  }

  return errors;
}

export function validateSpotForm(form: ParkingSpotForm): string[] {
  const errors: string[] = [];

  if (!form.code.trim()) {
    errors.push("Укажите код места");
  }
  if (!isPositive(form.widthMeters)) {
    errors.push("Ширина места должна быть больше 0");
  }
  if (!isPositive(form.lengthMeters)) {
    errors.push("Длина места должна быть больше 0");
  }
  if (!isPositive(form.displayWidth)) {
    errors.push("Ширина на схеме должна быть больше 0");
  }
  if (!isPositive(form.displayHeight)) {
    errors.push("Высота на схеме должна быть больше 0");
  }
  if (Number.isNaN(form.x) || Number.isNaN(form.y) || Number.isNaN(form.rotationDeg)) {
    errors.push("Координаты и поворот должны быть числами");
  }

  return errors;
}

export function validateLayoutElementForm(form: ParkingLayoutElementForm): string[] {
  const errors: string[] = [];

  if (!LAYOUT_ELEMENT_TYPES.includes(form.elementType)) {
    errors.push("Выберите тип элемента схемы");
  }
  if (!isPositive(form.displayWidth)) {
    errors.push("Ширина элемента на схеме должна быть больше 0");
  }
  if (!isPositive(form.displayHeight)) {
    errors.push("Высота элемента на схеме должна быть больше 0");
  }
  if (Number.isNaN(form.x) || Number.isNaN(form.y) || Number.isNaN(form.rotationDeg)) {
    errors.push("Координаты и поворот элемента должны быть числами");
  }
  if (form.sortOrder < 0 || Number.isNaN(form.sortOrder)) {
    errors.push("Порядок элемента должен быть не меньше 0");
  }

  return errors;
}

export function toParkingLotRequest(form: ParkingLotForm): ParkingLotRequest {
  return {
    code: form.code.trim(),
    name: form.name.trim(),
    address: form.address.trim() || undefined,
    defaultLot: form.defaultLot,
    active: form.active
  };
}

export function toParkingLevelRequest(form: ParkingLevelForm): ParkingLevelRequest {
  return {
    code: form.code.trim(),
    name: form.name.trim(),
    levelType: form.levelType,
    sortOrder: form.sortOrder,
    schemeWidth: form.schemeWidth,
    schemeHeight: form.schemeHeight,
    backgroundImageUrl: form.backgroundImageUrl.trim() || undefined,
    active: form.active
  };
}

export function toParkingSpotRequest(form: ParkingSpotForm): ParkingSpotRequest {
  return {
    code: form.code.trim(),
    zoneCode: form.zoneCode.trim() || undefined,
    spotType: form.spotType,
    placementType: form.placementType,
    widthMeters: form.widthMeters,
    lengthMeters: form.lengthMeters,
    x: form.x,
    y: form.y,
    displayWidth: form.displayWidth,
    displayHeight: form.displayHeight,
    rotationDeg: form.rotationDeg,
    active: form.active
  };
}

export function toParkingLayoutElementRequest(form: ParkingLayoutElementForm): ParkingLayoutElementRequest {
  return {
    elementType: form.elementType,
    label: form.label.trim() || undefined,
    x: form.x,
    y: form.y,
    displayWidth: form.displayWidth,
    displayHeight: form.displayHeight,
    rotationDeg: form.rotationDeg,
    sortOrder: form.sortOrder,
    active: form.active
  };
}

function defaultLayoutElementLabel(elementType: LayoutElementType): string {
  const labels: Record<LayoutElementType, string> = {
    ROAD: "Проезд",
    ENTRY: "Въезд",
    EXIT: "Выезд",
    GATE: "Шлагбаум"
  };

  return labels[elementType];
}

function isPositive(value: number): boolean {
  return !Number.isNaN(value) && value > 0;
}
