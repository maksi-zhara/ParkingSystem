import type {
  AvailabilityStatus,
  LayoutElementType,
  LevelType,
  PlacementType,
  ReservationStatus,
  RoleCode,
  SpotType
} from "../types";

export function roleLabel(role: RoleCode): string {
  const labels: Record<RoleCode, string> = {
    TEACHER: "Преподаватель",
    TECHNICAL_STAFF: "Технический работник",
    PARKING_ADMIN: "Администратор парковки"
  };

  return labels[role];
}

export function reservationStatusLabel(status: ReservationStatus): string {
  const labels: Record<ReservationStatus, string> = {
    RESERVED: "Активна",
    CANCELLED: "Отменена",
    COMPLETED: "Завершена",
    EXPIRED: "Истекла"
  };

  return labels[status];
}

export function availabilityLabel(status: AvailabilityStatus): string {
  const labels: Record<AvailabilityStatus, string> = {
    AVAILABLE: "Свободно",
    OCCUPIED: "Занято",
    DOES_NOT_FIT: "Не подходит",
    INACTIVE: "Отключено"
  };

  return labels[status];
}

export function levelTypeLabel(type: LevelType): string {
  const labels: Record<LevelType, string> = {
    SURFACE: "Наземный",
    UNDERGROUND: "Подземный",
    MULTI_LEVEL: "Многоуровневый"
  };

  return labels[type];
}

export function spotTypeLabel(type: SpotType): string {
  const labels: Record<SpotType, string> = {
    STANDARD: "Стандартное",
    LARGE: "Увеличенное",
    BUS: "Автобусное",
    SERVICE: "Служебное"
  };

  return labels[type];
}

export function placementTypeLabel(type: PlacementType): string {
  const labels: Record<PlacementType, string> = {
    PERPENDICULAR: "Перпендикулярное",
    PARALLEL: "Параллельное",
    BUS: "Автобусное",
    SERVICE: "Служебное"
  };

  return labels[type];
}

export function layoutElementTypeLabel(type: LayoutElementType): string {
  const labels: Record<LayoutElementType, string> = {
    ROAD: "Проезд",
    ENTRY: "Въезд",
    EXIT: "Выезд",
    GATE: "Шлагбаум"
  };

  return labels[type];
}
